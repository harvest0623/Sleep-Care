package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.entity.MemberPlan;
import com.sleep.system.service.ShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：商城、购物车、订单与会员
 */
@RestController
@RequestMapping("/api/pc")
@RequiredArgsConstructor
public class PcShopController {

    private final ShopService shopService;

    public record CartBody(Long productId, Integer quantity) {
    }

    public record CartUpdateBody(Integer quantity, Integer checked) {
    }

    public record OrderBody(List<Map<String, Object>> items, String receiver, String phone,
                            String address, String remark, Boolean fromCart) {
    }

    public record RefundBody(String reason) {
    }

    public record SubscribeBody(Long planId) {
    }

    @GetMapping("/products")
    public Result<List<Map<String, Object>>> products(@RequestParam(required = false) String category,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String sort) {
        return Result.success(shopService.products(category, keyword, sort));
    }

    @GetMapping("/products/{id}")
    public Result<Map<String, Object>> product(@PathVariable Long id) {
        return Result.success(shopService.productDetail(id));
    }

    @GetMapping("/cart")
    public Result<List<Map<String, Object>>> cart() {
        return Result.success(shopService.cart());
    }

    @PostMapping("/cart")
    public Result<Map<String, Object>> addCart(@RequestBody CartBody body) {
        return Result.success(shopService.addCart(body.productId(), body.quantity()));
    }

    @PutMapping("/cart/{id}")
    public Result<Map<String, Object>> updateCart(@PathVariable Long id, @RequestBody CartUpdateBody body) {
        return Result.success(shopService.updateCart(id, body.quantity(), body.checked()));
    }

    @DeleteMapping("/cart/{id}")
    public Result<Void> removeCart(@PathVariable Long id) {
        shopService.removeCart(id);
        return Result.success();
    }

    @GetMapping("/orders")
    public Result<List<Map<String, Object>>> orders(@RequestParam(required = false) String status) {
        return Result.success(shopService.orders(status));
    }

    @PostMapping("/orders")
    public Result<Map<String, Object>> createOrder(@RequestBody OrderBody body) {
        return Result.success(shopService.createOrder(body.items(), body.receiver(), body.phone(),
                body.address(), body.remark(), Boolean.TRUE.equals(body.fromCart())));
    }

    @GetMapping("/orders/{id}")
    public Result<Map<String, Object>> order(@PathVariable Long id) {
        return Result.success(shopService.orderDetail(id));
    }

    @PostMapping("/orders/{id}/pay")
    public Result<Map<String, Object>> pay(@PathVariable Long id) {
        return Result.success(shopService.pay(id));
    }

    @PostMapping("/orders/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        shopService.cancel(id);
        return Result.success();
    }

    @PostMapping("/orders/{id}/refund")
    public Result<Map<String, Object>> refund(@PathVariable Long id, @RequestBody RefundBody body) {
        return Result.success(shopService.refund(id, body.reason()));
    }

    @GetMapping("/member/plans")
    public Result<List<MemberPlan>> memberPlans() {
        return Result.success(shopService.memberPlans());
    }

    @PostMapping("/member/subscribe")
    public Result<Map<String, Object>> subscribe(@RequestBody SubscribeBody body) {
        return Result.success(shopService.subscribe(body.planId()));
    }
}
