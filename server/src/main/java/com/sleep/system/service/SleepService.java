package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.AppUser;
import com.sleep.system.entity.MorningCheckin;
import com.sleep.system.entity.SleepRecord;
import com.sleep.system.mapper.AppUserMapper;
import com.sleep.system.mapper.MorningCheckinMapper;
import com.sleep.system.mapper.SleepRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 睡眠数据服务：首页概览、日报、趋势、日历、补录
 */
@Service
@RequiredArgsConstructor
public class SleepService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final String[] WEEK_LABELS = {"一", "二", "三", "四", "五", "六", "日"};

    private final SleepRecordMapper recordMapper;

    private final AppUserMapper userMapper;

    private final MorningCheckinMapper morningCheckinMapper;

    public List<SleepRecord> recordsOf(Long userId) {
        return recordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .orderByDesc(SleepRecord::getSleepDate));
    }

    public SleepRecord latest(Long userId) {
        List<SleepRecord> list = recordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .orderByDesc(SleepRecord::getSleepDate)
                .last("limit 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    public Map<String, Object> overview() {
        Long userId = UserContext.requireUserId();
        AppUser user = userMapper.selectById(userId);
        List<SleepRecord> all = recordsOf(userId);
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> userVO = new LinkedHashMap<>();
        userVO.put("id", user.getId());
        userVO.put("nickname", user.getNickname());
        userVO.put("avatar", user.getAvatar());
        userVO.put("memberLevel", user.getMemberLevel());
        userVO.put("memberExpireAt", user.getMemberExpireAt());
        result.put("user", userVO);
        result.put("today", LocalDate.now().format(DATE_FMT));
        result.put("dateLabel", dateLabel(LocalDate.now()));

        List<SleepRecord> week = lastDays(all, 7);
        List<SleepRecord> prevWeek = recordsBetween(all, 7, 14);
        double avgHours = week.isEmpty() ? 0 : week.stream().mapToInt(SleepRecord::getTotalMinutes).average().orElse(0) / 60.0;
        double prevAvgHours = prevWeek.isEmpty() ? 0 : prevWeek.stream().mapToInt(SleepRecord::getTotalMinutes).average().orElse(0) / 60.0;
        double avgScore = week.isEmpty() ? 0 : week.stream().mapToInt(SleepRecord::getScore).average().orElse(0);
        Map<String, Object> weekly = new LinkedHashMap<>();
        weekly.put("avgHours", round(avgHours, 1));
        weekly.put("hoursDelta", round(avgHours - prevAvgHours, 1));
        weekly.put("avgScore", Math.round(avgScore));
        weekly.put("scoreLevel", levelOf((int) Math.round(avgScore)));
        weekly.put("recordDays", week.size());
        result.put("weekly", weekly);
        result.put("streakDays", streakDays(all));
        result.put("lastNight", latest(userId) == null ? null : toVO(latest(userId)));
        result.put("trend7", trend(7));
        result.put("recent", recordsOf(userId).stream().limit(5).map(this::toVO).collect(Collectors.toList()));
        return result;
    }

    public Map<String, Object> daily(String date) {
        Long userId = UserContext.requireUserId();
        LocalDate target = date == null || date.isBlank() ? LocalDate.now().minusDays(1) : LocalDate.parse(date);
        SleepRecord record = recordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .eq(SleepRecord::getSleepDate, target));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", target.format(DATE_FMT));
        result.put("dateLabel", dateLabel(target));
        result.put("record", record == null ? null : toVO(record));
        result.put("morningCheckin", morningCheckinOn(target.plusDays(1)));
        if (record != null) {
            result.put("tips", buildTips(record));
            SleepRecord previous = recordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                    .eq(SleepRecord::getUserId, userId)
                    .lt(SleepRecord::getSleepDate, target)
                    .orderByDesc(SleepRecord::getSleepDate)
                    .last("limit 1"));
            result.put("previous", previous == null ? null : toVO(previous));
        }
        return result;
    }

    /**
     * 指定日期的晨间状态打卡，用于日报的「次晨状态」联动
     */
    private Map<String, Object> morningCheckinOn(LocalDate date) {
        MorningCheckin checkin = morningCheckinMapper.selectOne(new LambdaQueryWrapper<MorningCheckin>()
                .eq(MorningCheckin::getUserId, UserContext.requireUserId())
                .eq(MorningCheckin::getCheckinDate, date));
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

    public List<Map<String, Object>> trend(int days) {
        Long userId = UserContext.requireUserId();
        int span = Math.max(1, days);
        List<SleepRecord> all = recordsOf(userId);
        Map<LocalDate, SleepRecord> map = all.stream()
                .collect(Collectors.toMap(SleepRecord::getSleepDate, item -> item, (a, b) -> a));
        List<Map<String, Object>> list = new ArrayList<>();
        LocalDate start = LocalDate.now().minusDays(span - 1L);
        for (int i = 0; i < span; i++) {
            LocalDate date = start.plusDays(i);
            SleepRecord record = map.get(date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date.format(DATE_FMT));
            item.put("label", String.valueOf(WEEK_LABELS[date.getDayOfWeek().getValue() - 1]));
            item.put("day", date.getDayOfMonth());
            item.put("hours", record == null ? 0 : round(record.getTotalMinutes() / 60.0, 1));
            item.put("score", record == null ? 0 : record.getScore());
            item.put("deep", record == null ? 0 : record.getDeepMinutes());
            item.put("light", record == null ? 0 : record.getLightMinutes());
            item.put("rem", record == null ? 0 : record.getRemMinutes());
            item.put("awake", record == null ? 0 : record.getAwakeMinutes());
            item.put("latency", record == null ? 0 : record.getLatencyMinutes());
            item.put("wakeCount", record == null ? 0 : record.getWakeCount());
            item.put("bedTime", record == null ? null : record.getBedTime());
            item.put("bedMinutes", record == null ? 0 : bedMinutes(record.getBedTime()));
            list.add(item);
        }
        return list;
    }

    public Map<String, Object> trendSummary(int days) {
        List<Map<String, Object>> list = trend(days);
        List<Map<String, Object>> valid = list.stream().filter(item -> ((Number) item.get("score")).intValue() > 0)
                .collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("days", days);
        result.put("list", list);
        double avgHours = valid.stream().mapToDouble(item -> ((Number) item.get("hours")).doubleValue()).average().orElse(0);
        double avgScore = valid.stream().mapToInt(item -> ((Number) item.get("score")).intValue()).average().orElse(0);
        int avgLatency = (int) Math.round(valid.stream().mapToInt(item -> ((Number) item.get("latency")).intValue()).average().orElse(0));
        int avgWake = (int) Math.round(valid.stream().mapToInt(item -> ((Number) item.get("wakeCount")).intValue()).average().orElse(0));
        result.put("avgHours", round(avgHours, 1));
        result.put("avgScore", Math.round(avgScore));
        result.put("avgLatency", avgLatency);
        result.put("avgWake", avgWake);
        result.put("best", valid.stream().max(Comparator.comparingInt(item -> ((Number) item.get("score")).intValue())).orElse(null));
        result.put("regularity", regularity(list));
        return result;
    }

    public Map<String, Object> calendar(String month) {
        Long userId = UserContext.requireUserId();
        LocalDate first = month == null || month.isBlank() ? LocalDate.now().withDayOfMonth(1)
                : LocalDate.parse(month + "-01");
        LocalDate end = first.plusMonths(1).minusDays(1);
        List<SleepRecord> list = recordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .between(SleepRecord::getSleepDate, first, end)
                .orderByAsc(SleepRecord::getSleepDate));
        Map<LocalDate, SleepRecord> map = list.stream()
                .collect(Collectors.toMap(SleepRecord::getSleepDate, item -> item, (a, b) -> a));
        List<Map<String, Object>> days = new ArrayList<>();
        for (LocalDate date = first; !date.isAfter(end); date = date.plusDays(1)) {
            SleepRecord record = map.get(date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date.format(DATE_FMT));
            item.put("day", date.getDayOfMonth());
            item.put("score", record == null ? null : record.getScore());
            item.put("hours", record == null ? null : round(record.getTotalMinutes() / 60.0, 1));
            item.put("level", record == null ? null : record.getScoreLevel());
            days.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("month", first.format(MONTH_FMT));
        result.put("firstWeekday", first.getDayOfWeek().getValue());
        result.put("days", days);
        return result;
    }

    public Map<String, Object> saveRecord(String date, String bedTime, String wakeTime, Integer deepMinutes,
                                          Integer awakeMinutes, Integer latencyMinutes, Integer wakeCount, String note) {
        Long userId = UserContext.requireUserId();
        LocalDate sleepDate = date == null || date.isBlank() ? LocalDate.now().minusDays(1) : LocalDate.parse(date);
        if (bedTime == null || wakeTime == null) {
            throw new BusinessException("请填写入睡与起床时间");
        }
        int total = minutesBetween(bedTime, wakeTime);
        if (total <= 0) {
            throw new BusinessException("起床时间需晚于入睡时间");
        }
        int deep = deepMinutes == null ? (int) Math.round(total * 0.22) : Math.min(deepMinutes, total);
        int awake = awakeMinutes == null ? 24 : Math.min(awakeMinutes, total - deep);
        int remain = total - deep - awake;
        int light = (int) Math.round(remain * 0.66);
        int rem = remain - light;
        SleepRecord record = recordMapper.selectOne(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .eq(SleepRecord::getSleepDate, sleepDate));
        boolean isNew = record == null;
        if (isNew) {
            record = new SleepRecord();
            record.setUserId(userId);
            record.setSleepDate(sleepDate);
        }
        record.setBedTime(bedTime);
        record.setWakeTime(wakeTime);
        record.setTotalMinutes(total);
        record.setDeepMinutes(deep);
        record.setLightMinutes(light);
        record.setRemMinutes(rem);
        record.setAwakeMinutes(awake);
        record.setLatencyMinutes(latencyMinutes);
        record.setWakeCount(wakeCount);
        record.setNote(note);
        record.setSource(2);
        int score = scoreOf(total, deep, awake, latencyMinutes, wakeCount);
        record.setScore(score);
        record.setScoreLevel(levelOf(score));
        if (isNew) {
            recordMapper.insert(record);
        } else {
            recordMapper.updateById(record);
        }
        return toVO(record);
    }

    public Map<String, Object> toVO(SleepRecord record) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", record.getId());
        vo.put("date", record.getSleepDate().format(DATE_FMT));
        vo.put("dateLabel", dateLabel(record.getSleepDate()));
        vo.put("bedTime", record.getBedTime());
        vo.put("wakeTime", record.getWakeTime());
        vo.put("totalMinutes", record.getTotalMinutes());
        vo.put("durationLabel", durationLabel(record.getTotalMinutes()));
        vo.put("hours", round(record.getTotalMinutes() / 60.0, 1));
        vo.put("deepMinutes", record.getDeepMinutes());
        vo.put("lightMinutes", record.getLightMinutes());
        vo.put("remMinutes", record.getRemMinutes());
        vo.put("awakeMinutes", record.getAwakeMinutes());
        vo.put("deepRate", record.getTotalMinutes() == 0 ? 0 : Math.round(record.getDeepMinutes() * 100f / record.getTotalMinutes()));
        vo.put("score", record.getScore());
        vo.put("scoreLevel", record.getScoreLevel());
        vo.put("latencyMinutes", record.getLatencyMinutes());
        vo.put("wakeCount", record.getWakeCount());
        vo.put("avgHeartRate", record.getAvgHeartRate());
        vo.put("note", record.getNote());
        vo.put("source", record.getSource());
        return vo;
    }

    private List<String> buildTips(SleepRecord record) {
        List<String> tips = new ArrayList<>();
        if (record.getLatencyMinutes() != null && record.getLatencyMinutes() > 30) {
            tips.add("入睡耗时超过 30 分钟，睡前 30 分钟可以尝试 4-7-8 呼吸练习。");
        }
        if (record.getDeepMinutes() * 100f / Math.max(1, record.getTotalMinutes()) < 20) {
            tips.add("深睡占比偏低，建议固定起床时间，并在睡前减少屏幕光线。");
        }
        if (record.getWakeCount() != null && record.getWakeCount() >= 2) {
            tips.add("夜间觉醒 " + record.getWakeCount() + " 次，可以尝试连续的白噪音掩盖环境突发声。");
        }
        if (record.getTotalMinutes() < 420) {
            tips.add("总睡眠不足 7 小时，今晚试着把上床时间提前 20 分钟。");
        }
        if (tips.isEmpty()) {
            tips.add("昨晚的睡眠结构很不错，保持当前的睡前节奏即可。");
        }
        return tips.stream().limit(3).collect(Collectors.toList());
    }

    private int scoreOf(int total, int deep, int awake, Integer latency, Integer wakeCount) {
        double durationScore = Math.min(1.0, total / 480.0) * 45;
        double deepScore = Math.min(1.0, (deep * 100.0 / total) / 22.0) * 30;
        double latencyPenalty = latency == null ? 0 : Math.min(15, latency / 4.0);
        double wakePenalty = wakeCount == null ? 0 : Math.min(10, wakeCount * 2.5);
        double awakePenalty = Math.min(10, awake / 12.0);
        int score = (int) Math.round(durationScore + deepScore + 25 - latencyPenalty - wakePenalty - awakePenalty);
        return Math.max(30, Math.min(99, score));
    }

    private String levelOf(int score) {
        if (score >= 85) {
            return "优秀";
        }
        if (score >= 75) {
            return "良好";
        }
        if (score >= 60) {
            return "一般";
        }
        return "偏差";
    }

    private int streakDays(List<SleepRecord> all) {
        Set<LocalDate> dates = all.stream().map(SleepRecord::getSleepDate).collect(Collectors.toSet());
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

    private List<SleepRecord> lastDays(List<SleepRecord> all, int days) {
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        return all.stream().filter(item -> !item.getSleepDate().isBefore(start)).collect(Collectors.toList());
    }

    private List<SleepRecord> recordsBetween(List<SleepRecord> all, int from, int to) {
        LocalDate start = LocalDate.now().minusDays(to - 1L);
        LocalDate end = LocalDate.now().minusDays(from);
        return all.stream().filter(item -> !item.getSleepDate().isBefore(start) && !item.getSleepDate().isAfter(end))
                .collect(Collectors.toList());
    }

    private int regularity(List<Map<String, Object>> list) {
        List<Integer> hours = list.stream().map(item -> ((Number) item.get("hours")).intValue())
                .filter(value -> value > 0).collect(Collectors.toList());
        if (hours.size() < 2) {
            return 0;
        }
        double avg = hours.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = hours.stream().mapToDouble(value -> Math.pow(value - avg, 2)).average().orElse(0);
        return (int) Math.max(0, Math.round(100 - Math.sqrt(variance) * 18));
    }

    private double bedMinutes(String bedTime) {
        if (bedTime == null || bedTime.isBlank()) {
            return 0;
        }
        int minutes = toMinutes(bedTime);
        if (minutes < 12 * 60) {
            minutes += 24 * 60;
        }
        return Math.round(minutes / 6.0) / 10.0;
    }

    private int minutesBetween(String bedTime, String wakeTime) {        int bed = toMinutes(bedTime);
        int wake = toMinutes(wakeTime);
        if (wake <= bed) {
            wake += 24 * 60;
        }
        return wake - bed;
    }

    private int toMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    public String dateLabel(LocalDate date) {
        String week = "周" + WEEK_LABELS[date.getDayOfWeek().getValue() - 1];
        return date.getMonthValue() + " 月 " + date.getDayOfMonth() + " 日 " + week;
    }

    public String durationLabel(int minutes) {
        return (minutes / 60) + "h " + (minutes % 60) + "m";
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }

    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}
