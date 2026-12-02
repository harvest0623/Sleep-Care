package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 助眠音频
 */
@Data
@TableName("sound")
public class Sound {

    private Long id;

    private String title;

    private String category;

    private Integer durationSeconds;

    private String coverColor;

    private String coverUrl;

    private String audioUrl;

    private String description;

    private String tags;

    private Integer playCount;

    private Integer favoriteCount;

    private Integer featured;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
