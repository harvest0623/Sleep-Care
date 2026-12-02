package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 动态点赞
 */
@Data
@TableName("post_like")
public class PostLike {

    private Long id;

    private Long postId;

    private Long userId;

    private LocalDateTime createdAt;
}
