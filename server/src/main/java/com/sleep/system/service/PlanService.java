package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.PlanCheckin;
import com.sleep.system.entity.PlanTask;
import com.sleep.system.entity.SleepPlan;
import com.sleep.system.entity.UserPlan;
import com.sleep.system.mapper.PlanCheckinMapper;
import com.sleep.system.mapper.PlanTaskMapper;
import com.sleep.system.mapper.SleepPlanMapper;
import com.sleep.system.mapper.UserPlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 助眠计划服务
 */
@Service
@RequiredArgsConstructor
public class PlanService {

    private final SleepPlanMapper planMapper;

    private final PlanTaskMapper taskMapper;

    private final UserPlanMapper userPlanMapper;

    private final PlanCheckinMapper checkinMapper;

    public List<Map<String, Object>> plans(String goal, Integer days) {
        LambdaQueryWrapper<SleepPlan> wrapper = new LambdaQueryWrapper<SleepPlan>()
                .eq(SleepPlan::getStatus, 1)
                .eq(goal != null && !goal.isBlank() && !"全部".equals(goal), SleepPlan::getGoal, goal)
                .eq(days != null && days > 0, SleepPlan::getDays, days)
                .orderByDesc(SleepPlan::getParticipants);
        Long userId = UserContext.getUserId();
        Set<Long> joined = joinedPlanIds(userId);
        return planMapper.selectList(wrapper).stream().map(plan -> {
            Map<String, Object> vo = planVO(plan);
            vo.put("joined", joined.contains(plan.getId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public Map<String, Object> planDetail(Long id) {
        SleepPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        Map<String, Object> vo = planVO(plan);
        List<PlanTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<PlanTask>()
                .eq(PlanTask::getPlanId, id)
                .orderByAsc(PlanTask::getDayIndex).orderByAsc(PlanTask::getSort));
        Map<Integer, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (PlanTask task : tasks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", task.getId());
            item.put("title", task.getTitle());
            item.put("type", task.getTaskType());
            grouped.computeIfAbsent(task.getDayIndex(), key -> new ArrayList<>()).add(item);
        }
        List<Map<String, Object>> dayList = new ArrayList<>();
        grouped.forEach((day, items) -> {
            Map<String, Object> dayVO = new LinkedHashMap<>();
            dayVO.put("day", day);
            dayVO.put("tasks", items);
            dayList.add(dayVO);
        });
        vo.put("schedule", dayList);
        vo.put("joined", joinedPlanIds(UserContext.getUserId()).contains(id));
        return vo;
    }

    public Map<String, Object> myPlan() {
        Long userId = UserContext.requireUserId();
        UserPlan userPlan = userPlanMapper.selectOne(new LambdaQueryWrapper<UserPlan>()
                .eq(UserPlan::getUserId, userId)
                .eq(UserPlan::getStatus, 1)
                .orderByDesc(UserPlan::getId)
                .last("limit 1"));
        if (userPlan == null) {
            return null;
        }
        SleepPlan plan = planMapper.selectById(userPlan.getPlanId());
        int currentDay = Math.min(plan.getDays(), (int) (LocalDate.now().toEpochDay() - userPlan.getStartDate().toEpochDay()) + 1);
        List<PlanTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<PlanTask>()
                .eq(PlanTask::getPlanId, plan.getId())
                .eq(PlanTask::getDayIndex, currentDay)
                .orderByAsc(PlanTask::getSort));
        List<PlanCheckin> checkins = checkinMapper.selectList(new LambdaQueryWrapper<PlanCheckin>()
                .eq(PlanCheckin::getUserPlanId, userPlan.getId()));
        Set<Long> doneTaskIds = checkins.stream().map(PlanCheckin::getTaskId).collect(Collectors.toSet());
        List<Map<String, Object>> taskList = new ArrayList<>();
        for (PlanTask task : tasks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", task.getId());
            item.put("title", task.getTitle());
            item.put("type", task.getTaskType());
            item.put("done", doneTaskIds.contains(task.getId()));
            taskList.add(item);
        }
        long todayDone = taskList.stream().filter(item -> (Boolean) item.get("done")).count();
        Map<String, Object> vo = planVO(plan);
        vo.put("userPlanId", userPlan.getId());
        vo.put("startDate", userPlan.getStartDate());
        vo.put("currentDay", currentDay);
        vo.put("todayTasks", taskList);
        vo.put("todayDone", todayDone);
        vo.put("todayTotal", taskList.size());
        vo.put("progress", Math.round(currentDay * 100f / plan.getDays()));
        vo.put("checkinDates", checkins.stream().map(PlanCheckin::getCheckinDate).distinct()
                .sorted().collect(Collectors.toList()));
        vo.put("totalCheckins", checkins.size());
        return vo;
    }

    @Transactional
    public Map<String, Object> join(Long planId) {
        Long userId = UserContext.requireUserId();
        SleepPlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        UserPlan exists = userPlanMapper.selectOne(new LambdaQueryWrapper<UserPlan>()
                .eq(UserPlan::getUserId, userId)
                .eq(UserPlan::getPlanId, planId)
                .eq(UserPlan::getStatus, 1));
        if (exists != null) {
            return myPlan();
        }
        UserPlan userPlan = new UserPlan();
        userPlan.setUserId(userId);
        userPlan.setPlanId(planId);
        userPlan.setStartDate(LocalDate.now());
        userPlan.setCurrentDay(1);
        userPlan.setStatus(1);
        userPlanMapper.insert(userPlan);
        plan.setParticipants((plan.getParticipants() == null ? 0 : plan.getParticipants()) + 1);
        planMapper.updateById(plan);
        return myPlan();
    }

    @Transactional
    public Map<String, Object> checkin(Long taskId) {
        Long userId = UserContext.requireUserId();
        UserPlan userPlan = userPlanMapper.selectOne(new LambdaQueryWrapper<UserPlan>()
                .eq(UserPlan::getUserId, userId)
                .eq(UserPlan::getStatus, 1)
                .orderByDesc(UserPlan::getId)
                .last("limit 1"));
        if (userPlan == null) {
            throw new BusinessException("请先加入一个助眠计划");
        }
        PlanTask task = taskMapper.selectById(taskId);
        if (task == null || !task.getPlanId().equals(userPlan.getPlanId())) {
            throw new BusinessException("任务不属于当前计划");
        }
        PlanCheckin exists = checkinMapper.selectOne(new LambdaQueryWrapper<PlanCheckin>()
                .eq(PlanCheckin::getUserPlanId, userPlan.getId())
                .eq(PlanCheckin::getTaskId, taskId)
                .eq(PlanCheckin::getCheckinDate, LocalDate.now()));
        if (exists == null) {
            PlanCheckin checkin = new PlanCheckin();
            checkin.setUserPlanId(userPlan.getId());
            checkin.setUserId(userId);
            checkin.setTaskId(taskId);
            checkin.setCheckinDate(LocalDate.now());
            checkinMapper.insert(checkin);
        }
        return myPlan();
    }

    public Map<String, Object> planVO(SleepPlan plan) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", plan.getId());
        vo.put("title", plan.getTitle());
        vo.put("subtitle", plan.getSubtitle());
        vo.put("goal", plan.getGoal());
        vo.put("days", plan.getDays());
        vo.put("coverColor", plan.getCoverColor());
        vo.put("coverUrl", plan.getCoverUrl());
        vo.put("tags", plan.getTags());
        vo.put("participants", plan.getParticipants());
        vo.put("completionRate", plan.getCompletionRate());
        vo.put("description", plan.getDescription());
        return vo;
    }

    private Set<Long> joinedPlanIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return userPlanMapper.selectList(new LambdaQueryWrapper<UserPlan>()
                        .eq(UserPlan::getUserId, userId)
                        .eq(UserPlan::getStatus, 1))
                .stream().map(UserPlan::getPlanId).collect(Collectors.toSet());
    }
}
