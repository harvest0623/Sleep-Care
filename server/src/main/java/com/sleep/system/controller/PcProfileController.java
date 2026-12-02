package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户端 PC：个人中心
 */
@RestController
@RequestMapping("/api/pc/profile")
@RequiredArgsConstructor
public class PcProfileController {

    private final HomeService homeService;

    public record ProfileBody(String nickname, Integer gender, String remindTime, Integer difficulty, Integer latency) {
    }

    @GetMapping
    public Result<Map<String, Object>> profile() {
        return Result.success(homeService.profile());
    }

    @PutMapping
    public Result<Void> update(@RequestBody ProfileBody body) {
        homeService.updateProfile(body.nickname(), body.gender(), body.remindTime(),
                body.difficulty(), body.latency());
        return Result.success();
    }
}
