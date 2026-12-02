package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 助眠商品
 */
@Data
@TableName("product")
public class Product {

    private Long id;

    private String name;

    private String category;

    private BigDecimal price;

    private BigDecimal memberPrice;

    private Integer stock;

    private Integer sales;

    private String coverColor;

    private String coverUrl;

    private String description;

    private String tags;

    private BigDecimal rating;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
}
