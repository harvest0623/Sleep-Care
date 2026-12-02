package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车
 */
@Data
@TableName("cart_item")
public class CartItem {

    private Long id;

    private Long userId;

    private Long productId;

    private Integer quantity;

    private Integer checked;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
