package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 播放历史
 */
@Data
@TableName("play_history")
public class PlayHistory {

    private Long id;

    private Long userId;

    private Long soundId;

    private LocalDateTime playedAt;
}
