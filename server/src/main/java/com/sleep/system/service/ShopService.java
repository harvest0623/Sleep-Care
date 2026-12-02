package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.AppUser;
import com.sleep.system.entity.CartItem;
import com.sleep.system.entity.MemberPlan;
import com.sleep.system.entity.Order;
import com.sleep.system.entity.OrderItem;
import com.sleep.system.entity.OrderLogistics;
import com.sleep.system.entity.Product;
import com.sleep.system.mapper.AppUserMapper;
import com.sleep.system.mapper.CartItemMapper;
import com.sleep.system.mapper.MemberPlanMapper;
import com.sleep.system.mapper.OrderItemMapper;
import com.sleep.system.mapper.OrderLogisticsMapper;
import com.sleep.system.mapper.OrderMapper;
import com.sleep.system.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商城、购物车、订单与会员服务
 */
@Service
@RequiredArgsConstructor
public class ShopService {

    private final ProductMapper productMapper;

    private final CartItemMapper cartMapper;

    private final OrderMapper orderMapper;

    private final OrderItemMapper orderItemMapper;

    private final OrderLogisticsMapper logisticsMapper;

    private final MemberPlanMapper memberPlanMapper;

    private final AppUserMapper userMapper;

    public List<Map<String, Object>> products(String category, String keyword, String sort) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .eq(category != null && !category.isBlank() && !"全部".equals(category), Product::getCategory, category)
                .like(keyword != null && !keyword.isBlank(), Product::getName, keyword);
        if ("priceAsc".equals(sort)) {
            wrapper.orderByAsc(Product::getPrice);
        } else if ("priceDesc".equals(sort)) {
            wrapper.orderByDesc(Product::getPrice);
        } else if ("new".equals(sort)) {
            wrapper.orderByDesc(Product::getCreatedAt);
        } else {
            wrapper.orderByDesc(Product::getSales);
        }
        boolean member = isMember();
        return productMapper.selectList(wrapper).stream().map(item -> productVO(item, member))
                .collect(Collectors.toList());
    }

    public Map<String, Object> productDetail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        Map<String, Object> vo = productVO(product, isMember());
        vo.put("images", List.of(product.getCoverColor(), product.getCoverColor()));
        vo.put("highlights", List.of("天然材质", "7 天无理由退换", "满 199 包邮"));
        vo.put("related", products(product.getCategory(), null, null).stream()
                .filter(item -> !id.equals(item.get("id"))).limit(4).collect(Collectors.toList()));
        return vo;
    }

    public List<Map<String, Object>> cart() {
        Long userId = UserContext.requireUserId();
        boolean member = isMember();
        List<CartItem> items = cartMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId).orderByDesc(CartItem::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            if (product == null) {
                continue;
            }
            Map<String, Object> vo = productVO(product, member);
            vo.put("cartId", item.getId());
            vo.put("quantity", item.getQuantity());
            vo.put("checked", item.getChecked());
            vo.put("subtotal", priceOf(product, member).multiply(BigDecimal.valueOf(item.getQuantity())));
            list.add(vo);
        }
        return list;
    }

    public Map<String, Object> addCart(Long productId, Integer quantity) {
        Long userId = UserContext.requireUserId();
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        CartItem exists = cartMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId).eq(CartItem::getProductId, productId));
        if (exists == null) {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(quantity == null ? 1 : Math.max(1, quantity));
            item.setChecked(1);
            cartMapper.insert(item);
        } else {
            exists.setQuantity(exists.getQuantity() + (quantity == null ? 1 : quantity));
            cartMapper.updateById(exists);
        }
        return Map.of("count", cartCount());
    }

    public Map<String, Object> updateCart(Long cartId, Integer quantity, Integer checked) {
        Long userId = UserContext.requireUserId();
        CartItem item = cartMapper.selectById(cartId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException(404, "购物车条目不存在");
        }
        if (quantity != null) {
            item.setQuantity(Math.max(1, quantity));
        }
        if (checked != null) {
            item.setChecked(checked);
        }
        cartMapper.updateById(item);
        return Map.of("count", cartCount());
    }

    public void removeCart(Long cartId) {
        Long userId = UserContext.requireUserId();
        CartItem item = cartMapper.selectById(cartId);
        if (item != null && item.getUserId().equals(userId)) {
            cartMapper.deleteById(cartId);
        }
    }

    public long cartCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return 0;
        }
        return cartMapper.selectCount(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));
    }

    @Transactional
    public Map<String, Object> createOrder(List<Map<String, Object>> items, String receiver, String phone,
                                           String address, String remark, boolean fromCart) {
        Long userId = UserContext.requireUserId();
        if (items == null || items.isEmpty()) {
            throw new BusinessException("订单中没有商品");
        }
        boolean member = isMember();
        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        for (Map<String, Object> raw : items) {
            Long productId = Long.valueOf(String.valueOf(raw.get("productId")));
            int quantity = Integer.parseInt(String.valueOf(raw.getOrDefault("quantity", 1)));
            Product product = productMapper.selectById(productId);
            if (product == null) {
                throw new BusinessException("商品已下架");
            }
            if (product.getStock() != null && product.getStock() < quantity) {
                throw new BusinessException("「" + product.getName() + "」库存不足");
            }
            BigDecimal price = priceOf(product, member);
            total = total.add(price.multiply(BigDecimal.valueOf(quantity)));
            OrderItem item = new OrderItem();
            item.setProductId(productId);
            item.setProductName(product.getName());
            item.setCoverColor(product.getCoverColor());
            item.setPrice(price);
            item.setQuantity(quantity);
            orderItems.add(item);
        }
        BigDecimal discount = member ? total.multiply(new BigDecimal("0.1")).setScale(2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO;
        Order order = new Order();
        order.setOrderNo("SO" + System.currentTimeMillis());
        order.setUserId(userId);
        order.setOrderType("商品");
        order.setTotalAmount(total);
        order.setDiscountAmount(discount);
        order.setPayAmount(total.subtract(discount));
        order.setStatus("待付款");
        order.setReceiver(receiver);
        order.setPhone(phone);
        order.setAddress(address);
        order.setRemark(remark);
        orderMapper.insert(order);
        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
            Product product = productMapper.selectById(item.getProductId());
            if (product != null) {
                product.setStock(Math.max(0, product.getStock() - item.getQuantity()));
                product.setSales((product.getSales() == null ? 0 : product.getSales()) + item.getQuantity());
                productMapper.updateById(product);
            }
        }
        if (fromCart) {
            for (Map<String, Object> raw : items) {
                Product product = productMapper.selectById(Long.valueOf(String.valueOf(raw.get("productId"))));
                if (product != null) {
                    cartMapper.delete(new LambdaQueryWrapper<CartItem>()
                            .eq(CartItem::getUserId, userId).eq(CartItem::getProductId, product.getId()));
                }
            }
        }
        return orderDetail(order.getId());
    }

    public List<Map<String, Object>> orders(String status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, UserContext.requireUserId())
                .orderByDesc(Order::getCreatedAt);
        if (status != null && !status.isBlank() && !"全部".equals(status)) {
            if ("售后".equals(status)) {
                wrapper.in(Order::getStatus, List.of("退款中", "已退款"));
            } else {
                wrapper.eq(Order::getStatus, status);
            }
        }
        return orderMapper.selectList(wrapper).stream().map(this::orderVO).collect(Collectors.toList());
    }

    public Map<String, Object> orderDetail(Long id) {
        Order order = requireOwnOrder(id);
        Map<String, Object> vo = orderVO(order);
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, id));
        vo.put("items", items);
        vo.put("logistics", logisticsMapper.selectList(new LambdaQueryWrapper<OrderLogistics>()
                .eq(OrderLogistics::getOrderId, id).orderByDesc(OrderLogistics::getSort)));
        return vo;
    }

    public Map<String, Object> pay(Long id) {
        Order order = requireOwnOrder(id);
        if (!"待付款".equals(order.getStatus())) {
            throw new BusinessException("当前订单不可支付");
        }
        order.setStatus("待发货");
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);
        OrderLogistics logistics = new OrderLogistics();
        logistics.setOrderId(order.getId());
        logistics.setTrackTime(LocalDateTime.now());
        logistics.setContent("订单支付成功，商家正在准备发货");
        logistics.setSort(1);
        logisticsMapper.insert(logistics);
        return orderDetail(id);
    }

    public void cancel(Long id) {
        Order order = requireOwnOrder(id);
        if (!"待付款".equals(order.getStatus())) {
            throw new BusinessException("仅待付款订单可以取消");
        }
        order.setStatus("已取消");
        orderMapper.updateById(order);
    }

    public Map<String, Object> refund(Long id, String reason) {
        Order order = requireOwnOrder(id);
        if (!List.of("待发货", "待收货", "已完成").contains(order.getStatus())) {
            throw new BusinessException("当前订单不可申请售后");
        }
        order.setStatus("退款中");
        order.setRemark(reason);
        orderMapper.updateById(order);
        return orderDetail(id);
    }

    public List<MemberPlan> memberPlans() {
        return memberPlanMapper.selectList(new LambdaQueryWrapper<MemberPlan>()
                .eq(MemberPlan::getStatus, 1).orderByAsc(MemberPlan::getPrice));
    }

    @Transactional
    public Map<String, Object> subscribe(Long planId) {
        Long userId = UserContext.requireUserId();
        MemberPlan plan = memberPlanMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "会员方案不存在");
        }
        AppUser user = userMapper.selectById(userId);
        LocalDateTime base = user.getMemberExpireAt() != null && user.getMemberExpireAt().isAfter(LocalDateTime.now())
                ? user.getMemberExpireAt() : LocalDateTime.now();
        user.setMemberLevel(1);
        user.setMemberExpireAt(base.plusDays(plan.getDurationDays()));
        userMapper.updateById(user);
        Order order = new Order();
        order.setOrderNo("MO" + System.currentTimeMillis());
        order.setUserId(userId);
        order.setOrderType("会员");
        order.setTotalAmount(plan.getPrice());
        order.setPayAmount(plan.getPrice());
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setStatus("已完成");
        order.setPayTime(LocalDateTime.now());
        order.setReceiver(user.getNickname());
        order.setPhone(user.getPhone());
        orderMapper.insert(order);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("memberLevel", 1);
        result.put("memberExpireAt", user.getMemberExpireAt());
        result.put("orderNo", order.getOrderNo());
        return result;
    }

    private Order requireOwnOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null || !order.getUserId().equals(UserContext.requireUserId())) {
            throw new BusinessException(404, "订单不存在");
        }
        return order;
    }

    private boolean isMember() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return false;
        }
        AppUser user = userMapper.selectById(userId);
        return user != null && user.getMemberLevel() != null && user.getMemberLevel() > 0
                && (user.getMemberExpireAt() == null || user.getMemberExpireAt().isAfter(LocalDateTime.now()));
    }

    private BigDecimal priceOf(Product product, boolean member) {
        if (member && product.getMemberPrice() != null && product.getMemberPrice().compareTo(BigDecimal.ZERO) > 0) {
            return product.getMemberPrice();
        }
        return product.getPrice();
    }

    private Map<String, Object> productVO(Product product, boolean member) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", product.getId());
        vo.put("name", product.getName());
        vo.put("category", product.getCategory());
        vo.put("price", product.getPrice());
        vo.put("memberPrice", product.getMemberPrice());
        vo.put("currentPrice", priceOf(product, member));
        vo.put("stock", product.getStock());
        vo.put("sales", product.getSales());
        vo.put("coverColor", product.getCoverColor());
        vo.put("coverUrl", product.getCoverUrl());
        vo.put("description", product.getDescription());
        vo.put("tags", product.getTags());
        vo.put("rating", product.getRating());
        vo.put("status", product.getStatus());
        return vo;
    }

    private Map<String, Object> orderVO(Order order) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", order.getId());
        vo.put("orderNo", order.getOrderNo());
        vo.put("orderType", order.getOrderType());
        vo.put("totalAmount", order.getTotalAmount());
        vo.put("payAmount", order.getPayAmount());
        vo.put("discountAmount", order.getDiscountAmount());
        vo.put("status", order.getStatus());
        vo.put("receiver", order.getReceiver());
        vo.put("phone", order.getPhone());
        vo.put("address", order.getAddress());
        vo.put("remark", order.getRemark());
        vo.put("payTime", order.getPayTime());
        vo.put("createdAt", order.getCreatedAt());
        vo.put("items", orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, order.getId())));
        return vo;
    }
}
