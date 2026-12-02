package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 计划任务模板
 */
@Data
@TableName("plan_task")
public class PlanTask {

    private Long id;

    private Long planId;

    private Integer dayIndex;

    private String title;

    private String taskType;

    private Integer sort;
}
