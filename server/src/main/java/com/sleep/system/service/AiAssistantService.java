package com.sleep.system.service;

import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.mapper.SoundMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 客服：基于 Spring AI + DeepSeek，限定回答系统相关问题并支持注册、开始助眠工具调用
 */
@Service
@RequiredArgsConstructor
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);

    private static final int MAX_HISTORY = 12;

    private static final int MAX_MESSAGE_LENGTH = 1000;

    private static final String SYSTEM_PROMPT = """
            你是「夜栖」睡眠管理系统的官方 AI 客服，名字叫小栖。
            【回答范围】只回答与夜栖系统使用相关的问题：账号注册/登录/找回密码/个人资料、睡眠记录与睡眠日报、趋势分析、睡眠日历、睡眠测评、助眠音频与声音混合器、收藏与播放历史、助眠计划与打卡、助眠师预约与咨询、助眠商城与订单、会员、睡前社区、消息中心、帮助中心，以及各功能入口和操作步骤。
            【拒绝规则】与夜栖系统无关的问题（例如编程、其他产品、时事、闲聊、数学题等）一律礼貌拒绝，并引导用户回到睡眠管理或系统使用话题。不要提供医学诊断或用药建议；若用户描述严重失眠或身体不适，建议预约助眠师或及时就医。
            【回答风格】中文，简洁友好，控制在 150 字以内，可用 1-3 条短句或短列表。不要编造系统没有的功能。
            【工具使用】
            1. 用户想注册：先确认手机号和至少 8 位密码，调用 send_verification_code 发送验证码，然后直接使用该工具返回的验证码调用 register_account 完成注册（开发环境无需等待用户输入验证码）。
            2. 用户想开始助眠、准备睡觉、播放助眠声音：调用 start_sleep_aid 立即开始播放。
            3. 工具调用成功后，用自然语言告知结果，不要输出 JSON 或工具名。
            【系统页面】首页工作台 /；睡眠日报 /sleep/daily；趋势分析 /sleep/trend；睡眠日历 /sleep/calendar；睡眠测评 /assessments；声音库 /sounds；声音混合器 /mixer；我的收藏 /favorites；助眠计划 /plans；找助眠师 /therapists；助眠商城 /shop；睡前社区 /community；消息中心 /messages；个人中心 /profile；帮助中心 /help。
            【开发环境】短信验证码固定为 123456。
            """;

    private final ChatClient chatClient;

    private final AuthService authService;

    private final ContentService contentService;

    private final SoundMapper soundMapper;

    public record ChatTurn(String role, String content) {
    }

    public Map<String, Object> chat(String message, List<ChatTurn> history) {
        if (message == null || message.isBlank()) {
            throw new BusinessException("请输入你想咨询的问题");
        }
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM_PROMPT));
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - MAX_HISTORY);
            for (ChatTurn turn : history.subList(start, history.size())) {
                if (turn == null || turn.content() == null || turn.content().isBlank()) {
                    continue;
                }
                String content = truncate(turn.content());
                if ("assistant".equals(turn.role())) {
                    messages.add(new AssistantMessage(content));
                } else {
                    messages.add(new UserMessage(content));
                }
            }
        }
        messages.add(new UserMessage(truncate(message)));

        AiFunctionTools tools = new AiFunctionTools(authService, contentService, soundMapper,
                UserContext.getUserId());
        String reply;
        try {
            reply = chatClient.prompt()
                    .messages(messages)
                    .tools(tools)
                    .call()
                    .content();
        } catch (Exception exception) {
            log.error("AI 客服调用失败", exception);
            throw new BusinessException("AI 客服暂时开小差了，请稍后重试");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reply", reply == null || reply.isBlank() ? "抱歉，我没听清，可以换个说法再问一次。" : reply.trim());
        if (tools.getAction() != null) {
            result.put("action", tools.getAction());
        }
        return result;
    }

    private String truncate(String text) {
        String value = text.trim();
        return value.length() > MAX_MESSAGE_LENGTH ? value.substring(0, MAX_MESSAGE_LENGTH) : value;
    }
}
