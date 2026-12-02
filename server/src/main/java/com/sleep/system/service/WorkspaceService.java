package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.AppUserProfile;
import com.sleep.system.entity.BedtimeRitualCheckin;
import com.sleep.system.entity.MixPreset;
import com.sleep.system.entity.MorningCheckin;
import com.sleep.system.entity.SleepRecord;
import com.sleep.system.mapper.AppUserProfileMapper;
import com.sleep.system.mapper.BedtimeRitualCheckinMapper;
import com.sleep.system.mapper.MorningCheckinMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 首页工作台扩展服务：睡眠洞察、服务待办、继续收听、睡前仪式与晨间打卡
 */
@Service
@RequiredArgsConstructor
public class WorkspaceService {

    private static final int NIGHT_TARGET_MINUTES = 480;

    private static final int[] MILESTONES = {7, 30, 100, 365};

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final SleepService sleepService;

    private final ContentService contentService;

    private final MessageService messageService;

    private final ShopService shopService;

    private final TherapistService therapistService;

    private final AppUserProfileMapper profileMapper;

    private final MorningCheckinMapper morningCheckinMapper;

    private final BedtimeRitualCheckinMapper ritualCheckinMapper;

    /**
     * 首页工作台扩展数据，供 /pc/home 聚合返回
     */
    public Map<String, Object> extras() {
        Long userId = UserContext.requireUserId();
        List<SleepRecord> records = sleepService.recordsOf(userId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sleepDebt", sleepDebt(records));
        result.put("bedtime", bedtime(userId));
        int regularity = regularity();
        result.put("regularity", regularity);
        result.put("regularityLabel", regularityLabel(regularity));
        result.put("insight", insight(records));
        result.put("milestone", milestone(records));
        result.put("todos", todos());
        result.put("continueListening", continueListening());
        result.put("mixes", mixes());
        result.put("morningCheckin", morningCheckin());
        result.put("moodTrend", moodTrend(records));
        result.put("rituals", rituals());
        return result;
    }

    public Map<String, Object> saveMorningCheckin(Integer energy, Integer mood, String note) {
        Long userId = UserContext.requireUserId();
        int safeEnergy = energy == null ? 3 : Math.max(1, Math.min(5, energy));
        int safeMood = mood == null ? 3 : Math.max(1, Math.min(5, mood));
        LocalDate today = LocalDate.now();
        MorningCheckin checkin = morningCheckinMapper.selectOne(new LambdaQueryWrapper<MorningCheckin>()
                .eq(MorningCheckin::getUserId, userId)
                .eq(MorningCheckin::getCheckinDate, today));
        boolean isNew = checkin == null;
        if (isNew) {
            checkin = new MorningCheckin();
            checkin.setUserId(userId);
            checkin.setCheckinDate(today);
        }
        checkin.setEnergy(safeEnergy);
        checkin.setMood(safeMood);
        checkin.setNote(note);
        if (isNew) {
            morningCheckinMapper.insert(checkin);
        } else {
            morningCheckinMapper.updateById(checkin);
        }
        return morningCheckin();
    }

    public Map<String, Object> toggleRitual(String ritualKey) {
        Long userId = UserContext.requireUserId();
        boolean known = rituals().get("items") instanceof List<?> items && items.stream()
                .anyMatch(item -> item instanceof Map<?, ?> map && ritualKey.equals(map.get("key")));
        if (!known) {
            throw new BusinessException("未知的睡前仪式");
        }
        LocalDate today = LocalDate.now();
        BedtimeRitualCheckin exists = ritualCheckinMapper.selectOne(
                new LambdaQueryWrapper<BedtimeRitualCheckin>()
                        .eq(BedtimeRitualCheckin::getUserId, userId)
                        .eq(BedtimeRitualCheckin::getCheckinDate, today)
                        .eq(BedtimeRitualCheckin::getRitualKey, ritualKey));
        if (exists == null) {
            BedtimeRitualCheckin checkin = new BedtimeRitualCheckin();
            checkin.setUserId(userId);
            checkin.setCheckinDate(today);
            checkin.setRitualKey(ritualKey);
            ritualCheckinMapper.insert(checkin);
        } else {
            ritualCheckinMapper.deleteById(exists.getId());
        }
        return rituals();
    }

    private Map<String, Object> sleepDebt(List<SleepRecord> records) {
        LocalDate start = LocalDate.now().minusDays(6);
        int total = records.stream()
                .filter(item -> !item.getSleepDate().isBefore(start))
                .mapToInt(SleepRecord::getTotalMinutes)
                .sum();
        double actualHours = round(total / 60.0, 1);
        double targetHours = 7 * NIGHT_TARGET_MINUTES / 60.0;
        double debtHours = Math.max(0, round(targetHours - actualHours, 1));
        String level = debtHours <= 2 ? "充足" : debtHours <= 5 ? "轻度" : "明显";
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("targetHours", targetHours);
        vo.put("actualHours", actualHours);
        vo.put("hours", debtHours);
        vo.put("level", level);
        vo.put("percent", Math.min(100, Math.round(actualHours * 100f / targetHours)));
        return vo;
    }

    private Map<String, Object> bedtime(Long userId) {
        AppUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<AppUserProfile>()
                .eq(AppUserProfile::getUserId, userId));
        String remindTime = profile == null || profile.getRemindTime() == null || profile.getRemindTime().isBlank()
                ? "22:30" : profile.getRemindTime().substring(0, Math.min(5, profile.getRemindTime().length()));
        int latency = profile == null || profile.getLatencyMinutes() == null ? 25 : profile.getLatencyMinutes();
        LocalTime target;
        try {
            target = LocalTime.parse(remindTime);
        } catch (Exception exception) {
            remindTime = "22:30";
            target = LocalTime.of(22, 30);
        }
        LocalTime now = LocalTime.now();
        int nextMinutes;
        String phase;
        int targetTotal = target.getHour() * 60 + target.getMinute();
        int nowTotal = now.getHour() * 60 + now.getMinute();
        if (nowTotal <= targetTotal) {
            nextMinutes = targetTotal - nowTotal;
            phase = "before";
        } else if (nowTotal < 6 * 60) {
            nextMinutes = 0;
            phase = "passed";
        } else {
            nextMinutes = 24 * 60 - nowTotal + targetTotal;
            phase = "before";
        }
        int sleepTotal = (targetTotal + latency) % (24 * 60);
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("remindTime", remindTime);
        vo.put("latencyMinutes", latency);
        vo.put("targetSleepTime", String.format("%02d:%02d", sleepTotal / 60, sleepTotal % 60));
        vo.put("minutesToBed", nextMinutes);
        vo.put("hoursToBed", round(nextMinutes / 60.0, 1));
        vo.put("phase", phase);
        return vo;
    }

    private int regularity() {
        List<Map<String, Object>> list = sleepService.trend(7);
        List<Double> beds = list.stream()
                .map(item -> ((Number) item.get("bedMinutes")).doubleValue())
                .filter(value -> value > 0)
                .collect(Collectors.toList());
        if (beds.size() < 2) {
            return 0;
        }
        double avg = beds.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = beds.stream().mapToDouble(value -> Math.pow(value - avg, 2)).average().orElse(0);
        return (int) Math.max(0, Math.min(100, Math.round(100 - Math.sqrt(variance) * 12)));
    }

    private String regularityLabel(int score) {
        if (score == 0) {
            return "记录不足";
        }
        if (score >= 85) {
            return "作息很稳定";
        }
        if (score >= 70) {
            return "较稳定";
        }
        if (score >= 50) {
            return "有波动";
        }
        return "波动明显";
    }

    private Map<String, Object> insight(List<SleepRecord> records) {
        SleepRecord latest = records.isEmpty() ? null : records.get(0);
        Map<String, Object> vo = new LinkedHashMap<>();
        String text;
        String path;
        String tone;
        if (latest == null) {
            text = "还没有昨晚的睡眠记录，补录后就能看到专属分析了。";
            path = "/sleep/calendar";
            tone = "neutral";
        } else {
            int wakeCount = latest.getWakeCount() == null ? 0 : latest.getWakeCount();
            int latency = latest.getLatencyMinutes() == null ? 0 : latest.getLatencyMinutes();
            int deepRate = latest.getTotalMinutes() == 0 ? 0
                    : Math.round(latest.getDeepMinutes() * 100f / latest.getTotalMinutes());
            LocalDate start = LocalDate.now().minusDays(6);
            List<SleepRecord> week = records.stream()
                    .filter(item -> !item.getSleepDate().isBefore(start)).collect(Collectors.toList());
            double avgHours = week.isEmpty() ? 0
                    : week.stream().mapToInt(SleepRecord::getTotalMinutes).sum() / 60.0 / week.size();
            if (wakeCount >= 2) {
                text = "昨晚夜醒 " + wakeCount + " 次，今晚睡前 30 分钟试试连续白噪音。";
                path = "/sounds";
                tone = "warn";
            } else if (deepRate < 20) {
                text = "深睡占比只有 " + deepRate + "%，睡前减少屏幕光会更有效。";
                path = "/sleep/daily";
                tone = "warn";
            } else if (latency > 30) {
                text = "入睡花了 " + latency + " 分钟，试试 4-7-8 呼吸放松。";
                path = "/sounds";
                tone = "warn";
            } else if (avgHours > 0 && avgHours < 7) {
                text = "近 7 天平均睡眠 " + round(avgHours, 1) + " 小时，今晚提前 20 分钟上床。";
                path = "/sleep/trend";
                tone = "warn";
            } else {
                text = "昨晚睡眠结构不错，保持现在的睡前节奏就好。";
                path = "/sleep/daily";
                tone = "good";
            }
        }
        vo.put("text", text);
        vo.put("path", path);
        vo.put("tone", tone);
        return vo;
    }

    private Map<String, Object> milestone(List<SleepRecord> records) {
        int streak = streakDays(records);
        Integer next = null;
        for (int mark : MILESTONES) {
            if (streak < mark) {
                next = mark;
                break;
            }
        }
        List<Integer> achieved = new ArrayList<>();
        for (int mark : MILESTONES) {
            if (streak >= mark) {
                achieved.add(mark);
            }
        }
        int progress = next == null ? 100 : Math.min(100, Math.round(streak * 100f / next));
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("streak", streak);
        vo.put("next", next);
        vo.put("progress", progress);
        vo.put("achieved", achieved);
        return vo;
    }

    private Map<String, Object> todos() {
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> items = new ArrayList<>();
        int pendingOrders = shopService.orders("待付款").size();
        if (pendingOrders > 0) {
            items.add(todoItem("order", "待付款订单", pendingOrders + " 笔订单等待支付",
                    pendingOrders, "/orders", "package"));
        }
        List<Map<String, Object>> upcoming = therapistService.myAppointments().stream()
                .filter(item -> {
                    Object date = item.get("date");
                    String status = String.valueOf(item.get("status"));
                    return date instanceof LocalDate value && !value.isBefore(today)
                            && !"已取消".equals(status) && !"已完成".equals(status);
                })
                .sorted(Comparator.comparing(item -> (LocalDate) item.get("date")))
                .collect(Collectors.toList());
        if (!upcoming.isEmpty()) {
            Map<String, Object> first = upcoming.get(0);
            items.add(todoItem("appointment", "助眠咨询预约",
                    first.get("therapistName") + " · " + whenLabel((LocalDate) first.get("date")),
                    upcoming.size(), "/appointments", "calendar"));
        }
        long unread = messageService.unreadCount();
        if (unread > 0) {
            items.add(todoItem("message", "未读消息", unread + " 条消息等待查看",
                    (int) unread, "/messages", "bell"));
        }
        long cart = shopService.cartCount();
        if (cart > 0) {
            items.add(todoItem("cart", "购物车商品", cart + " 件商品还未结算",
                    (int) cart, "/cart", "cart"));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", items.stream().mapToInt(item -> ((Number) item.get("count")).intValue()).sum());
        if (!upcoming.isEmpty()) {
            Map<String, Object> first = upcoming.get(0);
            Map<String, Object> next = new LinkedHashMap<>();
            next.put("id", first.get("id"));
            next.put("therapistName", first.get("therapistName"));
            next.put("date", first.get("date"));
            next.put("timeSlot", first.get("timeSlot"));
            next.put("status", first.get("status"));
            next.put("whenLabel", whenLabel((LocalDate) first.get("date")));
            result.put("nextAppointment", next);
        } else {
            result.put("nextAppointment", null);
        }
        return result;
    }

    private Map<String, Object> continueListening() {
        List<Map<String, Object>> history = contentService.playHistory();
        if (history.isEmpty()) {
            return null;
        }
        Map<String, Object> first = history.get(0);
        Object playedAt = first.get("playedAt");
        if (playedAt instanceof LocalDateTime time) {
            first.put("playedLabel", playedLabel(time));
        } else {
            first.put("playedLabel", "最近播放");
        }
        return first;
    }

    private List<Map<String, Object>> mixes() {
        List<MixPreset> presets = contentService.mixPresets();
        return presets.stream().limit(3).map(preset -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", preset.getId());
            item.put("name", preset.getName());
            item.put("tracks", preset.getTracks());
            return item;
        }).collect(Collectors.toList());
    }

    private Map<String, Object> morningCheckin() {
        MorningCheckin checkin = morningCheckinMapper.selectOne(new LambdaQueryWrapper<MorningCheckin>()
                .eq(MorningCheckin::getUserId, UserContext.requireUserId())
                .eq(MorningCheckin::getCheckinDate, LocalDate.now()));
        if (checkin == null) {
            return null;
        }
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("date", checkin.getCheckinDate().format(DATE_FMT));
        vo.put("energy", checkin.getEnergy());
        vo.put("mood", checkin.getMood());
        vo.put("note", checkin.getNote());
        return vo;
    }

    /**
     * 近 14 天晨间打卡与当晚睡眠记录的关联样本
     */
    private List<Map<String, Object>> moodTrend(List<SleepRecord> records) {
        Long userId = UserContext.requireUserId();
        LocalDate start = LocalDate.now().minusDays(13);
        List<MorningCheckin> checkins = morningCheckinMapper.selectList(new LambdaQueryWrapper<MorningCheckin>()
                .eq(MorningCheckin::getUserId, userId)
                .ge(MorningCheckin::getCheckinDate, start)
                .orderByAsc(MorningCheckin::getCheckinDate));
        Map<LocalDate, SleepRecord> recordMap = records.stream()
                .collect(Collectors.toMap(SleepRecord::getSleepDate, item -> item, (a, b) -> a));
        List<Map<String, Object>> list = new ArrayList<>();
        for (MorningCheckin checkin : checkins) {
            SleepRecord record = recordMap.get(checkin.getCheckinDate());
            if (record == null) {
                record = records.stream()
                        .filter(item -> !item.getSleepDate().isAfter(checkin.getCheckinDate()))
                        .findFirst()
                        .orElse(null);
            }
            if (record == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", checkin.getCheckinDate().format(DATE_FMT));
            item.put("label", checkin.getCheckinDate().getMonthValue() + " 月 "
                    + checkin.getCheckinDate().getDayOfMonth() + " 日");
            item.put("mood", checkin.getMood());
            item.put("energy", checkin.getEnergy());
            item.put("hours", round(record.getTotalMinutes() / 60.0, 1));
            item.put("score", record.getScore());
            list.add(item);
        }
        return list;
    }

    private Map<String, Object> rituals() {
        LocalDate today = LocalDate.now();
        Set<String> doneKeys = ritualCheckinMapper.selectList(new LambdaQueryWrapper<BedtimeRitualCheckin>()
                        .eq(BedtimeRitualCheckin::getUserId, UserContext.requireUserId())
                        .eq(BedtimeRitualCheckin::getCheckinDate, today))
                .stream().map(BedtimeRitualCheckin::getRitualKey).collect(Collectors.toSet());
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, String> ritual : ritualDefinitions()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", ritual.get("key"));
            item.put("title", ritual.get("title"));
            item.put("icon", ritual.get("icon"));
            item.put("done", doneKeys.contains(ritual.get("key")));
            items.add(item);
        }
        long doneCount = items.stream().filter(item -> (Boolean) item.get("done")).count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("doneCount", doneCount);
        result.put("total", items.size());
        result.put("progress", items.isEmpty() ? 0 : Math.round(doneCount * 100f / items.size()));
        return result;
    }

    private List<Map<String, String>> ritualDefinitions() {
        List<Map<String, String>> list = new ArrayList<>();
        list.add(ritual("screen", "放下手机，调暗灯光", "moon"));
        list.add(ritual("breath", "4-7-8 呼吸练习 3 组", "wave"));
        list.add(ritual("sound", "播放 15 分钟白噪音", "headphone"));
        list.add(ritual("body", "温水泡脚或淋浴", "leaf"));
        return list;
    }

    private Map<String, String> ritual(String key, String title, String icon) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("key", key);
        item.put("title", title);
        item.put("icon", icon);
        return item;
    }

    private Map<String, Object> todoItem(String key, String title, String sub, int count, String path, String icon) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("key", key);
        item.put("title", title);
        item.put("sub", sub);
        item.put("count", count);
        item.put("path", path);
        item.put("icon", icon);
        return item;
    }

    private String whenLabel(LocalDate date) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
        if (days <= 0) {
            return "今天";
        }
        if (days == 1) {
            return "明天";
        }
        return date.getMonthValue() + " 月 " + date.getDayOfMonth() + " 日";
    }

    private String playedLabel(LocalDateTime time) {
        LocalDate date = time.toLocalDate();
        if (date.equals(LocalDate.now())) {
            return "今天 " + time.format(TIME_FMT);
        }
        if (date.equals(LocalDate.now().minusDays(1))) {
            return "昨天 " + time.format(TIME_FMT);
        }
        return date.getMonthValue() + " 月 " + date.getDayOfMonth() + " 日 " + time.format(TIME_FMT);
    }

    private int streakDays(List<SleepRecord> records) {
        Set<LocalDate> dates = records.stream().map(SleepRecord::getSleepDate).collect(Collectors.toSet());
        LocalDate cursor = LocalDate.now();
        if (!dates.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }
        int count = 0;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }
}
