package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 睡眠记录
 */
@Data
@TableName("sleep_record")
public class SleepRecord {

    private Long id;

    private Long userId;

    private LocalDate sleepDate;

    private String bedTime;

    private String wakeTime;

    private Integer totalMinutes;

    private Integer deepMinutes;

    private Integer lightMinutes;

    private Integer remMinutes;

    private Integer awakeMinutes;

    private Integer score;

    private String scoreLevel;

    private Integer latencyMinutes;

    private Integer wakeCount;

    private Integer avgHeartRate;

    private String note;

    private Integer source;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
