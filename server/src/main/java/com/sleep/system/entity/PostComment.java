package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 动态评论
 */
@Data
@TableName("post_comment")
public class PostComment {

    private Long id;

    private Long postId;

    private Long userId;

    private String authorName;

    private String authorColor;

    private String content;

    private LocalDateTime createdAt;

    private Integer deleted;
}
