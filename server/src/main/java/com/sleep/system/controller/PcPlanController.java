package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：助眠计划与打卡
 */
@RestController
@RequestMapping("/api/pc/plans")
@RequiredArgsConstructor
public class PcPlanController {

    private final PlanService planService;

    @GetMapping
    public Result<List<Map<String, Object>>> plans(@RequestParam(required = false) String goal,
                                                   @RequestParam(required = false) Integer days) {
        return Result.success(planService.plans(goal, days));
    }

    @GetMapping("/mine")
    public Result<Map<String, Object>> mine() {
        return Result.success(planService.myPlan());
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(planService.planDetail(id));
    }

    @PostMapping("/{id}/join")
    public Result<Map<String, Object>> join(@PathVariable Long id) {
        return Result.success(planService.join(id));
    }

    @PostMapping("/tasks/{taskId}/checkin")
    public Result<Map<String, Object>> checkin(@PathVariable Long taskId) {
        return Result.success(planService.checkin(taskId));
    }
}
