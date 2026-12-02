package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帮助中心问答
 */
@Data
@TableName("help_faq")
public class HelpFaq {

    private Long id;

    private String category;

    private String question;

    private String answer;

    private Integer sort;
}
