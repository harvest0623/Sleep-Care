package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 混音预设
 */
@Data
@TableName("mix_preset")
public class MixPreset {

    private Long id;

    private Long userId;

    private String name;

    private String tracks;

    private LocalDateTime createdAt;
}
