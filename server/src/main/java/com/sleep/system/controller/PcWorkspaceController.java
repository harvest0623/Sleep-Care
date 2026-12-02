package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.WorkspaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户端 PC：工作台打卡
 */
@RestController
@RequestMapping("/api/pc/workspace")
@RequiredArgsConstructor
public class PcWorkspaceController {

    private final WorkspaceService workspaceService;

    public record MorningBody(Integer energy, Integer mood, String note) {
    }

    @GetMapping("/rituals")
    public Result<Map<String, Object>> rituals() {
        return Result.success(workspaceService.rituals());
    }

    @PostMapping("/morning-checkin")
    public Result<Map<String, Object>> morningCheckin(@RequestBody MorningBody body) {
        return Result.success(workspaceService.saveMorningCheckin(body.energy(), body.mood(), body.note()));
    }

    @PostMapping("/rituals/{key}/toggle")
    public Result<Map<String, Object>> toggleRitual(@PathVariable String key) {
        return Result.success(workspaceService.toggleRitual(key));
    }
}
