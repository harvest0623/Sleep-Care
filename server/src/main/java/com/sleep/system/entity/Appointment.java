package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 咨询预约
 */
@Data
@TableName("appointment")
public class Appointment {

    private Long id;

    private String appointmentNo;

    private Long userId;

    private Long therapistId;

    private LocalDate appointDate;

    private String timeSlot;

    private String mode;

    private BigDecimal price;

    private String status;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
