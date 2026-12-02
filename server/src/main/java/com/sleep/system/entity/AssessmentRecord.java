package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 测评记录
 */
@Data
@TableName("assessment_record")
public class AssessmentRecord {

    private Long id;

    private Long userId;

    private Long assessmentId;

    private Integer score;

    private String level;

    private String suggestion;

    private String answers;

    private String dimensionScores;

    private LocalDateTime createdAt;

    private Integer deleted;
}
