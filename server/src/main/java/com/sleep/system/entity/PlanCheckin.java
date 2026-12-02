package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 计划打卡记录
 */
@Data
@TableName("plan_checkin")
public class PlanCheckin {

    private Long id;

    private Long userPlanId;

    private Long userId;

    private Long taskId;

    private LocalDate checkinDate;

    private LocalDateTime createdAt;
}
