package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 社区动态
 */
@Data
@TableName("community_post")
public class CommunityPost {

    private Long id;

    private Long userId;

    private String authorName;

    private String authorColor;

    private String content;

    private String images;

    private String topic;

    private Integer likeCount;

    private Integer commentCount;

    private Integer status;

    private LocalDateTime createdAt;

    private Integer deleted;
}
