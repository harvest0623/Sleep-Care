package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.HomeService;
import com.sleep.system.service.SleepService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：首页、睡眠数据
 */
@RestController
@RequestMapping("/api/pc")
@RequiredArgsConstructor
public class PcSleepController {

    private final HomeService homeService;

    private final SleepService sleepService;

    public record RecordBody(String date, String bedTime, String wakeTime, Integer deepMinutes,
                             Integer awakeMinutes, Integer latencyMinutes, Integer wakeCount, String note) {
    }

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        return Result.success(homeService.home());
    }

    @GetMapping("/sleep/daily")
    public Result<Map<String, Object>> daily(@RequestParam(required = false) String date) {
        return Result.success(sleepService.daily(date));
    }

    @GetMapping("/sleep/records")
    public Result<List<Map<String, Object>>> records() {
        return Result.success(sleepService.recordsOf(com.sleep.system.common.UserContext.requireUserId())
                .stream().map(sleepService::toVO).toList());
    }

    @GetMapping("/sleep/trend")
    public Result<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.success(sleepService.trend(days));
    }

    @GetMapping("/sleep/trend/summary")
    public Result<Map<String, Object>> trendSummary(@RequestParam(defaultValue = "7") int days) {
        return Result.success(sleepService.trendSummary(days));
    }

    @GetMapping("/sleep/calendar")
    public Result<Map<String, Object>> calendar(@RequestParam(required = false) String month) {
        return Result.success(sleepService.calendar(month));
    }

    @GetMapping("/sleep/weekly")
    public Result<Map<String, Object>> weekly() {
        return Result.success(homeService.weeklyReport());
    }

    @PostMapping("/sleep/records")
    public Result<Map<String, Object>> saveRecord(@RequestBody RecordBody body) {
        return Result.success(sleepService.saveRecord(body.date(), body.bedTime(), body.wakeTime(),
                body.deepMinutes(), body.awakeMinutes(), body.latencyMinutes(), body.wakeCount(), body.note()));
    }
}
