package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 晨间状态打卡
 */
@Data
@TableName("morning_checkin")
public class MorningCheckin {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private LocalDate checkinDate;

    private Integer energy;

    private Integer mood;

    private String note;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
