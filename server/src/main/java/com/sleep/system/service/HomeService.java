package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.AppUser;
import com.sleep.system.entity.AppUserProfile;
import com.sleep.system.entity.Sound;
import com.sleep.system.mapper.AppUserMapper;
import com.sleep.system.mapper.AppUserProfileMapper;
import com.sleep.system.mapper.AssessmentRecordMapper;
import com.sleep.system.mapper.OrderMapper;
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
 * 首页聚合与个人中心服务
 */
@Service
@RequiredArgsConstructor
public class HomeService {

    private final SleepService sleepService;

    private final ContentService contentService;

    private final PlanService planService;

    private final MessageService messageService;

    private final ShopService shopService;

    private final WorkspaceService workspaceService;

    private final AppUserMapper userMapper;

    private final AppUserProfileMapper profileMapper;

    private final SoundMapper soundMapper;

    private final UserFavoriteMapper favoriteMapper;

    private final OrderMapper orderMapper;

    private final AssessmentRecordMapper assessmentRecordMapper;

    public Map<String, Object> home() {
        Map<String, Object> result = new LinkedHashMap<>(sleepService.overview());
        AppUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<AppUserProfile>()
                .eq(AppUserProfile::getUserId, UserContext.requireUserId()));
        if (profile != null && profile.getSleepDifficulty() != null) {
            String[] tags = {"睡得很好", "偶尔难入睡", "入睡困难", "多梦易醒", "严重失眠"};
            int index = Math.min(tags.length - 1, Math.max(0, profile.getSleepDifficulty() - 1));
            result.put("sleepTag", tags[index]);
        } else {
            result.put("sleepTag", "睡眠记录中");
        }
        result.put("plan", planService.myPlan());
        List<Sound> featured = soundMapper.selectList(new LambdaQueryWrapper<Sound>()
                .eq(Sound::getStatus, 1).eq(Sound::getFeatured, 1)
                .orderByDesc(Sound::getPlayCount).last("limit 3"));
        List<Map<String, Object>> recommends = featured.stream()
                .map(contentService::soundVO).collect(Collectors.toList());
        Map<String, Object> article = contentService.articles(null, null).stream().findFirst().orElse(null);
        if (article != null) {
            article.put("resultType", "article");
            recommends.add(article);
        }
        result.put("recommends", recommends);
        result.put("unread", messageService.unreadCount());
        result.put("cartCount", shopService.cartCount());
        result.putAll(workspaceService.extras());
        return result;
    }

    public Map<String, Object> weeklyReport() {
        List<Map<String, Object>> list = sleepService.trend(7);
        List<Map<String, Object>> valid = list.stream()
                .filter(item -> ((Number) item.get("score")).intValue() > 0).collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("avgHours", round(valid.stream().mapToDouble(item -> ((Number) item.get("hours")).doubleValue()).average().orElse(0), 1));
        result.put("avgScore", Math.round(valid.stream().mapToInt(item -> ((Number) item.get("score")).intValue()).average().orElse(0)));
        result.put("avgLatency", Math.round(valid.stream().mapToInt(item -> ((Number) item.get("latency")).intValue()).average().orElse(0)));
        result.put("avgWake", Math.round(valid.stream().mapToInt(item -> ((Number) item.get("wakeCount")).intValue()).average().orElse(0)));
        result.put("days", valid.size());
        List<Map<String, Object>> stage = new ArrayList<>();
        int deep = valid.stream().mapToInt(item -> ((Number) item.get("deep")).intValue()).sum();
        int light = valid.stream().mapToInt(item -> ((Number) item.get("light")).intValue()).sum();
        int rem = valid.stream().mapToInt(item -> ((Number) item.get("rem")).intValue()).sum();
        int awake = valid.stream().mapToInt(item -> ((Number) item.get("awake")).intValue()).sum();
        stage.add(stageItem("深睡", deep, "#3C3A8F"));
        stage.add(stageItem("浅睡", light, "#7A78E8"));
        stage.add(stageItem("REM", rem, "#B9B8F5"));
        stage.add(stageItem("清醒", awake, "#E5E5EA"));
        result.put("stages", stage);
        result.put("insights", List.of(
                "本周有 " + valid.size() + " 晚记录，平均睡眠 " + result.get("avgHours") + " 小时。",
                "深睡总时长为 " + (deep / 60) + " 小时，占全部睡眠的 " + (deep * 100 / Math.max(1, deep + light + rem)) + "%。",
                "建议继续保持固定起床时间，让生物钟更稳定。"));
        return result;
    }

    public Map<String, Object> profile() {
        Long userId = UserContext.requireUserId();
        AppUser user = userMapper.selectById(userId);
        AppUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<AppUserProfile>()
                .eq(AppUserProfile::getUserId, userId));
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", user.getId());
        vo.put("phone", user.getPhone());
        vo.put("nickname", user.getNickname());
        vo.put("avatar", user.getAvatar());
        vo.put("gender", user.getGender());
        vo.put("birthDate", user.getBirthDate());
        vo.put("memberLevel", user.getMemberLevel());
        vo.put("memberExpireAt", user.getMemberExpireAt());
        vo.put("profile", profile);
        vo.put("stats", Map.of(
                "sleepDays", sleepService.recordsOf(userId).size(),
                "favorites", favoriteMapper.selectCount(new LambdaQueryWrapper<com.sleep.system.entity.UserFavorite>()
                        .eq(com.sleep.system.entity.UserFavorite::getUserId, userId)),
                "orders", orderMapper.selectCount(new LambdaQueryWrapper<com.sleep.system.entity.Order>()
                        .eq(com.sleep.system.entity.Order::getUserId, userId)),
                "assessments", assessmentRecordMapper.selectCount(
                        new LambdaQueryWrapper<com.sleep.system.entity.AssessmentRecord>()
                                .eq(com.sleep.system.entity.AssessmentRecord::getUserId, userId))));
        return vo;
    }

    public void updateProfile(String nickname, Integer gender, String remindTime, Integer difficulty, Integer latency) {
        Long userId = UserContext.requireUserId();
        AppUser user = userMapper.selectById(userId);
        if (nickname != null && !nickname.isBlank()) {
            user.setNickname(nickname);
        }
        if (gender != null) {
            user.setGender(gender);
        }
        userMapper.updateById(user);
        AppUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<AppUserProfile>()
                .eq(AppUserProfile::getUserId, userId));
        boolean isNew = profile == null;
        if (isNew) {
            profile = new AppUserProfile();
            profile.setUserId(userId);
        }
        if (remindTime != null) {
            profile.setRemindTime(remindTime);
        }
        if (difficulty != null) {
            profile.setSleepDifficulty(difficulty);
        }
        if (latency != null) {
            profile.setLatencyMinutes(latency);
        }
        if (isNew) {
            profileMapper.insert(profile);
        } else {
            profileMapper.updateById(profile);
        }
    }

    private Map<String, Object> stageItem(String name, int minutes, String color) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("minutes", minutes);
        item.put("label", (minutes / 60) + "h" + (minutes % 60) + "m");
        item.put("color", color);
        return item;
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }
}
