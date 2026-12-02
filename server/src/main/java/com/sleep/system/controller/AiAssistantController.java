package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.AiAssistantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 AI 客服
 */
@RestController
@RequestMapping("/api/pc/ai")
@RequiredArgsConstructor
public class AiAssistantController {

    private final AiAssistantService aiAssistantService;

    public record ChatBody(String message, List<AiAssistantService.ChatTurn> history) {
    }

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@RequestBody ChatBody body) {
        return Result.success(aiAssistantService.chat(body.message(), body.history()));
    }
}
