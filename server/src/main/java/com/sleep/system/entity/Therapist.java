package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 助眠师
 */
@Data
@TableName("therapist")
public class Therapist {

    private Long id;

    private String name;

    private String title;

    private String avatarColor;

    private String avatarUrl;

    private BigDecimal rating;

    private Integer serviceCount;

    private Integer years;

    private String specialties;

    private String modes;

    private BigDecimal price;

    private String intro;

    private String certificates;

    private Integer available;

    private Integer deleted;
}
