package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 睡眠知识文章
 */
@Data
@TableName("article")
public class Article {

    private Long id;

    private String title;

    private String category;

    private String summary;

    private String content;

    private String coverColor;

    private String coverUrl;

    private Integer readMinutes;

    private Integer viewCount;

    private String author;

    private LocalDateTime publishedAt;

    private Integer status;

    private Integer deleted;
}
