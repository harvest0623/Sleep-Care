package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 咨询消息
 */
@Data
@TableName("consult_message")
public class ConsultMessage {

    private Long id;

    private Long appointmentId;

    private String senderType;

    private String senderName;

    private String content;

    private LocalDateTime createdAt;
}
