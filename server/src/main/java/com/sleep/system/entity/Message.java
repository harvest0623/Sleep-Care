package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内消息
 */
@Data
@TableName("message")
public class Message {

    private Long id;

    private Long userId;

    private String msgType;

    private String title;

    private String content;

    private Integer readFlag;

    private String bizType;

    private Long bizId;

    private LocalDateTime createdAt;

    private Integer deleted;
}
