package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户助眠计划
 */
@Data
@TableName("user_plan")
public class UserPlan {

    private Long id;

    private Long userId;

    private Long planId;

    private LocalDate startDate;

    private Integer currentDay;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
