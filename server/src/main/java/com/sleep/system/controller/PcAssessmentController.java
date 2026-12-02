package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：睡眠测评
 */
@RestController
@RequestMapping("/api/pc/assessments")
@RequiredArgsConstructor
public class PcAssessmentController {

    private final AssessmentService assessmentService;

    public record SubmitBody(List<Integer> answers) {
    }

    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.success(assessmentService.list());
    }

    @GetMapping("/records")
    public Result<List<Map<String, Object>>> records() {
        return Result.success(assessmentService.records());
    }

    @GetMapping("/records/{recordId}")
    public Result<Map<String, Object>> record(@PathVariable Long recordId) {
        return Result.success(assessmentService.recordDetail(recordId));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(assessmentService.detail(id));
    }

    @PostMapping("/{id}/submit")
    public Result<Map<String, Object>> submit(@PathVariable Long id, @RequestBody SubmitBody body) {
        return Result.success(assessmentService.submit(id, body.answers()));
    }
}
