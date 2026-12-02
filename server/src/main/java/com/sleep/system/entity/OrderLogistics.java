package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单物流轨迹
 */
@Data
@TableName("order_logistics")
public class OrderLogistics {

    private Long id;

    private Long orderId;

    private LocalDateTime trackTime;

    private String content;

    private Integer sort;
}
