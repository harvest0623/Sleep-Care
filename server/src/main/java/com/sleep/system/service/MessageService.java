package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.Message;
import com.sleep.system.mapper.MessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内消息服务
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageMapper messageMapper;

    public Map<String, Object> list(String type) {
        Long userId = UserContext.requireUserId();
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(type != null && !type.isBlank() && !"全部".equals(type), Message::getMsgType, type)
                .orderByDesc(Message::getCreatedAt);
        List<Message> list = messageMapper.selectList(wrapper);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("unread", unreadCount());
        return result;
    }

    public long unreadCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return 0;
        }
        return messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getReadFlag, 0));
    }

    public void read(Long id) {
        Message message = messageMapper.selectById(id);
        if (message != null && message.getUserId().equals(UserContext.requireUserId())) {
            message.setReadFlag(1);
            messageMapper.updateById(message);
        }
    }

    public void readAll() {
        List<Message> list = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, UserContext.requireUserId())
                .eq(Message::getReadFlag, 0));
        for (Message message : list) {
            message.setReadFlag(1);
            messageMapper.updateById(message);
        }
    }
}
