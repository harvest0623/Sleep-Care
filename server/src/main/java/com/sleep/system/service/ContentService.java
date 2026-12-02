package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.Article;
import com.sleep.system.entity.HelpFaq;
import com.sleep.system.entity.MixPreset;
import com.sleep.system.entity.PlayHistory;
import com.sleep.system.entity.Sound;
import com.sleep.system.entity.UserFavorite;
import com.sleep.system.mapper.ArticleMapper;
import com.sleep.system.mapper.HelpFaqMapper;
import com.sleep.system.mapper.MixPresetMapper;
import com.sleep.system.mapper.PlayHistoryMapper;
import com.sleep.system.mapper.SoundMapper;
import com.sleep.system.mapper.UserFavoriteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 内容服务：音频、文章、收藏、播放历史、帮助中心
 */
@Service
@RequiredArgsConstructor
public class ContentService {

    private final SoundMapper soundMapper;

    private final ArticleMapper articleMapper;

    private final UserFavoriteMapper favoriteMapper;

    private final PlayHistoryMapper playHistoryMapper;

    private final HelpFaqMapper faqMapper;

    private final MixPresetMapper mixPresetMapper;

    public List<String> soundCategories() {
        List<String> categories = new ArrayList<>();
        categories.add("全部");
        soundMapper.selectList(new LambdaQueryWrapper<Sound>().eq(Sound::getStatus, 1))
                .stream().map(Sound::getCategory).distinct().forEach(categories::add);
        return categories;
    }

    public List<Map<String, Object>> sounds(String category, String keyword, String duration, String sort) {
        LambdaQueryWrapper<Sound> wrapper = new LambdaQueryWrapper<Sound>()
                .eq(Sound::getStatus, 1)
                .eq(category != null && !category.isBlank() && !"全部".equals(category), Sound::getCategory, category)
                .like(keyword != null && !keyword.isBlank(), Sound::getTitle, keyword);
        if ("short".equals(duration)) {
            wrapper.lt(Sound::getDurationSeconds, 1200);
        } else if ("medium".equals(duration)) {
            wrapper.between(Sound::getDurationSeconds, 1200, 2400);
        } else if ("long".equals(duration)) {
            wrapper.gt(Sound::getDurationSeconds, 2400);
        }
        wrapper.eq("featured".equals(sort), Sound::getFeatured, 1);
        wrapper.orderByDesc("hot".equals(sort), Sound::getPlayCount).orderByDesc(Sound::getFeatured);
        return soundMapper.selectList(wrapper).stream().map(this::soundVO).collect(Collectors.toList());
    }

    public Map<String, Object> soundDetail(Long id) {
        Sound sound = soundMapper.selectById(id);
        if (sound == null) {
            throw new BusinessException(404, "音频不存在");
        }
        Map<String, Object> vo = soundVO(sound);
        vo.put("favorited", isFavorite("sound", id));
        vo.put("related", sounds(sound.getCategory(), null, null, null).stream()
                .filter(item -> !id.equals(item.get("id"))).limit(4).collect(Collectors.toList()));
        return vo;
    }

    public List<Map<String, Object>> articles(String category, String keyword) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .eq(category != null && !category.isBlank() && !"全部".equals(category), Article::getCategory, category)
                .and(keyword != null && !keyword.isBlank(), item -> item
                        .like(Article::getTitle, keyword).or().like(Article::getSummary, keyword))
                .orderByDesc(Article::getPublishedAt);
        return articleMapper.selectList(wrapper).stream().map(this::articleVO).collect(Collectors.toList());
    }

    public Map<String, Object> articleDetail(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在");
        }
        article.setViewCount(article.getViewCount() == null ? 1 : article.getViewCount() + 1);
        articleMapper.updateById(article);
        Map<String, Object> vo = articleVO(article);
        vo.put("content", article.getContent());
        vo.put("favorited", isFavorite("article", id));
        vo.put("related", articles(article.getCategory(), null).stream()
                .filter(item -> !id.equals(item.get("id"))).limit(3).collect(Collectors.toList()));
        return vo;
    }

    public List<String> articleCategories() {
        List<String> categories = new ArrayList<>();
        categories.add("全部");
        articleMapper.selectList(new LambdaQueryWrapper<Article>().eq(Article::getStatus, 1))
                .stream().map(Article::getCategory).distinct().forEach(categories::add);
        return categories;
    }

    public Map<String, Object> toggleFavorite(String type, Long targetId) {
        Long userId = UserContext.requireUserId();
        if (!List.of("sound", "article", "post").contains(type)) {
            throw new BusinessException("不支持的收藏类型");
        }
        UserFavorite exists = favoriteMapper.selectOne(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, type)
                .eq(UserFavorite::getTargetId, targetId));
        boolean favorited;
        if (exists == null) {
            UserFavorite favorite = new UserFavorite();
            favorite.setUserId(userId);
            favorite.setTargetType(type);
            favorite.setTargetId(targetId);
            favoriteMapper.insert(favorite);
            favorited = true;
        } else {
            favoriteMapper.deleteById(exists.getId());
            favorited = false;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("favorited", favorited);
        return result;
    }

    public boolean isFavorite(String type, Long targetId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return false;
        }
        return favoriteMapper.selectCount(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, type)
                .eq(UserFavorite::getTargetId, targetId)) > 0;
    }

    public List<Map<String, Object>> favorites(String type) {
        Long userId = UserContext.requireUserId();
        List<UserFavorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(type != null && !type.isBlank(), UserFavorite::getTargetType, type)
                .orderByDesc(UserFavorite::getCreatedAt));
        List<Map<String, Object>> list = new ArrayList<>();
        for (UserFavorite favorite : favorites) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("favoriteId", favorite.getId());
            item.put("type", favorite.getTargetType());
            item.put("targetId", favorite.getTargetId());
            item.put("createdAt", favorite.getCreatedAt());
            if ("sound".equals(favorite.getTargetType())) {
                Sound sound = soundMapper.selectById(favorite.getTargetId());
                if (sound != null) {
                    item.put("title", sound.getTitle());
                    item.put("subtitle", sound.getCategory() + " · " + (sound.getDurationSeconds() / 60) + " 分钟");
                    item.put("coverColor", sound.getCoverColor());
                    item.put("durationSeconds", sound.getDurationSeconds());
                }
            } else if ("article".equals(favorite.getTargetType())) {
                Article article = articleMapper.selectById(favorite.getTargetId());
                if (article != null) {
                    item.put("title", article.getTitle());
                    item.put("subtitle", "文章 · " + article.getReadMinutes() + " 分钟阅读");
                    item.put("coverColor", article.getCoverColor());
                }
            } else {
                item.put("title", "社区动态");
                item.put("subtitle", "动态");
            }
            list.add(item);
        }
        return list;
    }

    public void recordPlay(Long soundId) {
        Long userId = UserContext.requireUserId();
        PlayHistory history = new PlayHistory();
        history.setUserId(userId);
        history.setSoundId(soundId);
        playHistoryMapper.insert(history);
        Sound sound = soundMapper.selectById(soundId);
        if (sound != null) {
            sound.setPlayCount((sound.getPlayCount() == null ? 0 : sound.getPlayCount()) + 1);
            soundMapper.updateById(sound);
        }
    }

    public List<Map<String, Object>> playHistory() {
        Long userId = UserContext.requireUserId();
        List<PlayHistory> list = playHistoryMapper.selectList(new LambdaQueryWrapper<PlayHistory>()
                .eq(PlayHistory::getUserId, userId)
                .orderByDesc(PlayHistory::getPlayedAt)
                .last("limit 20"));
        return list.stream().map(item -> {
            Sound sound = soundMapper.selectById(item.getSoundId());
            Map<String, Object> vo = soundVO(sound);
            vo.put("playedAt", item.getPlayedAt());
            return vo;
        }).filter(item -> item.get("id") != null).collect(Collectors.toList());
    }

    public List<HelpFaq> faqs() {
        return faqMapper.selectList(new LambdaQueryWrapper<HelpFaq>().orderByAsc(HelpFaq::getSort));
    }

    public List<MixPreset> mixPresets() {
        return mixPresetMapper.selectList(new LambdaQueryWrapper<MixPreset>()
                .eq(MixPreset::getUserId, UserContext.requireUserId())
                .orderByDesc(MixPreset::getCreatedAt));
    }

    public MixPreset saveMix(String name, String tracks) {
        MixPreset preset = new MixPreset();
        preset.setUserId(UserContext.requireUserId());
        preset.setName(name == null || name.isBlank() ? "我的混音" : name);
        preset.setTracks(tracks);
        mixPresetMapper.insert(preset);
        return preset;
    }

    public List<Map<String, Object>> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        List<Map<String, Object>> list = new ArrayList<>();
        sounds(null, keyword, null, null).forEach(item -> {
            item.put("resultType", "sound");
            list.add(item);
        });
        articles(null, keyword).forEach(item -> {
            item.put("resultType", "article");
            list.add(item);
        });
        return list.stream().limit(10).collect(Collectors.toList());
    }

    public Map<String, Object> soundVO(Sound sound) {
        Map<String, Object> vo = new LinkedHashMap<>();
        if (sound == null) {
            return vo;
        }
        vo.put("id", sound.getId());
        vo.put("title", sound.getTitle());
        vo.put("category", sound.getCategory());
        vo.put("durationSeconds", sound.getDurationSeconds());
        vo.put("durationLabel", (sound.getDurationSeconds() / 60) + " 分钟");
        vo.put("coverColor", sound.getCoverColor());
        vo.put("coverUrl", sound.getCoverUrl());
        vo.put("description", sound.getDescription());
        vo.put("tags", sound.getTags());
        vo.put("playCount", sound.getPlayCount());
        vo.put("favoriteCount", sound.getFavoriteCount());
        vo.put("featured", sound.getFeatured());
        vo.put("favorited", isFavorite("sound", sound.getId()));
        return vo;
    }

    public Map<String, Object> articleVO(Article article) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", article.getId());
        vo.put("title", article.getTitle());
        vo.put("category", article.getCategory());
        vo.put("summary", article.getSummary());
        vo.put("coverColor", article.getCoverColor());
        vo.put("coverUrl", article.getCoverUrl());
        vo.put("readMinutes", article.getReadMinutes());
        vo.put("viewCount", article.getViewCount());
        vo.put("author", article.getAuthor());
        vo.put("publishedAt", article.getPublishedAt());
        return vo;
    }
}
