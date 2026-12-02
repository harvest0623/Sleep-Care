package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单明细
 */
@Data
@TableName("order_item")
public class OrderItem {

    private Long id;

    private Long orderId;

    private Long productId;

    private String productName;

    private String coverColor;

    private BigDecimal price;

    private Integer quantity;
}
