package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 助眠计划
 */
@Data
@TableName("sleep_plan")
public class SleepPlan {

    private Long id;

    private String title;

    private String subtitle;

    private String goal;

    private Integer days;

    private String coverColor;

    private String coverUrl;

    private String tags;

    private Integer participants;

    private Integer completionRate;

    private String description;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
