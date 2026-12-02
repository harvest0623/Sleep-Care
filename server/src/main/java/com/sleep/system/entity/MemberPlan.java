package com.sleep.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 会员方案
 */
@Data
@TableName("member_plan")
public class MemberPlan {

    private Long id;

    private String name;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private Integer durationDays;

    private String benefits;

    private Integer recommended;

    private Integer status;
}
