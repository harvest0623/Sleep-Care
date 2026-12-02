package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 测评题目
 */
@Data
@TableName("assessment_question")
public class AssessmentQuestion {

    private Long id;

    private Long assessmentId;

    private Integer sort;

    private String title;

    private String options;
}
