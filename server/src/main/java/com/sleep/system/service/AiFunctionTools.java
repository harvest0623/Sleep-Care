package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.entity.Sound;
import com.sleep.system.mapper.SoundMapper;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 客服可调用的业务工具，按请求创建，隔离不同用户的上下文
 */
public class AiFunctionTools {

    private final AuthService authService;

    private final ContentService contentService;

    private final SoundMapper soundMapper;

    private final Long userId;

    private Map<String, Object> action;

    public AiFunctionTools(AuthService authService, ContentService contentService,
                           SoundMapper soundMapper, Long userId) {
        this.authService = authService;
        this.contentService = contentService;
        this.soundMapper = soundMapper;
        this.userId = userId;
    }

    @Tool(name = "send_verification_code", description = "向用户手机号发送注册验证码，用户准备注册但还没有验证码时调用。")
    public String sendVerificationCode(@ToolParam(description = "11 位中国大陆手机号") String phone) {
        try {
            String code = authService.sendCode(phone);
            return "验证码已发送至 " + phone + "，开发环境验证码为 " + code + "，请立即用该验证码调用 register_account 完成注册。";
        } catch (BusinessException exception) {
            return "发送验证码失败：" + exception.getMessage();
        }
    }

    @Tool(name = "register_account",
            description = "注册新的夜栖账号。需要手机号、至少 8 位的密码和 6 位验证码；用户没有验证码时先调用 send_verification_code。")
    public String registerAccount(
            @ToolParam(description = "11 位中国大陆手机号") String phone,
            @ToolParam(description = "登录密码，至少 8 位") String password,
            @ToolParam(description = "6 位短信验证码，开发环境固定为 123456") String verificationCode) {
        if (userId != null) {
            return "当前已登录，无需再次注册。如需注册新账号，请先在页面右上角退出登录。";
        }
        try {
            authService.sendCode(phone);
            String code = verificationCode == null || verificationCode.isBlank() ? "123456" : verificationCode;
            Map<String, Object> result = authService.userRegister(phone, code, password);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", "registered");
            payload.put("token", result.get("token"));
            payload.put("user", result.get("user"));
            payload.put("path", "/");
            this.action = payload;
            Map<?, ?> user = (Map<?, ?>) result.get("user");
            return "注册成功，已为手机号 " + phone + " 创建账号并自动登录，昵称：" + user.get("nickname") + "。";
        } catch (BusinessException exception) {
            return "注册失败：" + exception.getMessage();
        }
    }

    @Tool(name = "start_sleep_aid",
            description = "立即开始助眠：为用户挑选助眠音频并打开播放器。用户说开始助眠、准备睡觉、播放助眠声音时调用。不指定音频时 soundId 传 0。")
    public String startSleepAid(@ToolParam(description = "可选，指定音频 ID；不传或传 0 表示自动推荐热门音频") Long soundId) {
        if (userId == null) {
            return "开始助眠需要先登录。请先在页面完成登录或注册后再试。";
        }
        Sound sound = null;
        if (soundId != null && soundId > 0) {
            sound = soundMapper.selectById(soundId);
        }
        if (sound == null) {
            List<Sound> sounds = soundMapper.selectList(new LambdaQueryWrapper<Sound>()
                    .eq(Sound::getStatus, 1)
                    .orderByDesc(Sound::getPlayCount)
                    .last("limit 1"));
            sound = sounds.isEmpty() ? null : sounds.get(0);
        }
        if (sound == null) {
            return "暂时没有可用的助眠音频，请稍后再试。";
        }
        contentService.recordPlay(sound.getId());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "start_sleep");
        payload.put("soundId", sound.getId());
        payload.put("title", sound.getTitle());
        payload.put("path", "/player/" + sound.getId());
        this.action = payload;
        return "已为你开始播放《" + sound.getTitle() + "》，正在进入沉浸式播放器。";
    }

    public Map<String, Object> getAction() {
        return action;
    }
}
