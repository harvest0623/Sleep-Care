package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.entity.HelpFaq;
import com.sleep.system.entity.MixPreset;
import com.sleep.system.service.ContentService;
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
 * 用户端 PC：音频、文章、收藏、帮助中心
 */
@RestController
@RequestMapping("/api/pc")
@RequiredArgsConstructor
public class PcContentController {

    private final ContentService contentService;

    public record FavoriteBody(String type, Long targetId) {
    }

    public record MixBody(String name, String tracks) {
    }

    @GetMapping("/sounds/categories")
    public Result<List<String>> soundCategories() {
        return Result.success(contentService.soundCategories());
    }

    @GetMapping("/sounds")
    public Result<List<Map<String, Object>>> sounds(@RequestParam(required = false) String category,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String duration,
                                                    @RequestParam(required = false) String sort) {
        return Result.success(contentService.sounds(category, keyword, duration, sort));
    }

    @GetMapping("/sounds/{id}")
    public Result<Map<String, Object>> sound(@PathVariable Long id) {
        return Result.success(contentService.soundDetail(id));
    }

    @PostMapping("/sounds/{id}/play")
    public Result<Void> play(@PathVariable Long id) {
        contentService.recordPlay(id);
        return Result.success();
    }

    @GetMapping("/play-history")
    public Result<List<Map<String, Object>>> history() {
        return Result.success(contentService.playHistory());
    }

    @GetMapping("/articles/categories")
    public Result<List<String>> articleCategories() {
        return Result.success(contentService.articleCategories());
    }

    @GetMapping("/articles")
    public Result<List<Map<String, Object>>> articles(@RequestParam(required = false) String category,
                                                      @RequestParam(required = false) String keyword) {
        return Result.success(contentService.articles(category, keyword));
    }

    @GetMapping("/articles/{id}")
    public Result<Map<String, Object>> article(@PathVariable Long id) {
        return Result.success(contentService.articleDetail(id));
    }

    @GetMapping("/favorites")
    public Result<List<Map<String, Object>>> favorites(@RequestParam(required = false) String type) {
        return Result.success(contentService.favorites(type));
    }

    @PostMapping("/favorites")
    public Result<Map<String, Object>> toggleFavorite(@RequestBody FavoriteBody body) {
        return Result.success(contentService.toggleFavorite(body.type(), body.targetId()));
    }

    @GetMapping("/faqs")
    public Result<List<HelpFaq>> faqs() {
        return Result.success(contentService.faqs());
    }

    @GetMapping("/mixes")
    public Result<List<MixPreset>> mixes() {
        return Result.success(contentService.mixPresets());
    }

    @PostMapping("/mixes")
    public Result<MixPreset> saveMix(@RequestBody MixBody body) {
        return Result.success(contentService.saveMix(body.name(), body.tracks()));
    }

    @GetMapping("/search")
    public Result<List<Map<String, Object>>> search(@RequestParam(required = false) String keyword) {
        return Result.success(contentService.search(keyword));
    }
}
