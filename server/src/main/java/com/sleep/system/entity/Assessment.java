package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 测评量表
 */
@Data
@TableName("assessment")
public class Assessment {

    private Long id;

    private String title;

    private String shortName;

    private String description;

    private Integer questionCount;

    private Integer durationMinutes;

    private Integer participants;

    private String coverColor;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
