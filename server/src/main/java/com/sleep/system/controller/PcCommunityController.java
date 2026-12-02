package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.service.CommunityService;
import com.sleep.system.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：社区与消息中心
 */
@RestController
@RequestMapping("/api/pc")
@RequiredArgsConstructor
public class PcCommunityController {

    private final CommunityService communityService;

    private final MessageService messageService;

    public record CommentBody(String content) {
    }

    @GetMapping("/posts")
    public Result<List<Map<String, Object>>> posts(@RequestParam(required = false) String topic,
                                                   @RequestParam(required = false) String keyword) {
        return Result.success(communityService.posts(topic, keyword));
    }

    @GetMapping("/posts/topics")
    public Result<List<String>> topics() {
        return Result.success(communityService.topics());
    }

    @GetMapping("/posts/{id}")
    public Result<Map<String, Object>> post(@PathVariable Long id) {
        return Result.success(communityService.postDetail(id));
    }

    @PostMapping("/posts/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.success(communityService.like(id));
    }

    @PostMapping("/posts/{id}/comments")
    public Result<Map<String, Object>> comment(@PathVariable Long id, @RequestBody CommentBody body) {
        return Result.success(communityService.comment(id, body.content()));
    }

    @GetMapping("/messages")
    public Result<Map<String, Object>> messages(@RequestParam(required = false) String type) {
        return Result.success(messageService.list(type));
    }

    @GetMapping("/messages/unread")
    public Result<Map<String, Object>> unread() {
        return Result.success(Map.of("unread", messageService.unreadCount()));
    }

    @PostMapping("/messages/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        messageService.read(id);
        return Result.success();
    }

    @PostMapping("/messages/read-all")
    public Result<Void> readAll() {
        messageService.readAll();
        return Result.success();
    }
}
