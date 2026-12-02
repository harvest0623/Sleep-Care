package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.Appointment;
import com.sleep.system.entity.ConsultMessage;
import com.sleep.system.entity.Therapist;
import com.sleep.system.mapper.AppointmentMapper;
import com.sleep.system.mapper.ConsultMessageMapper;
import com.sleep.system.mapper.TherapistMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 助眠师与咨询预约服务
 */
@Service
@RequiredArgsConstructor
public class TherapistService {

    private static final String[] SLOTS = {"10:00-10:50", "14:00-14:50", "19:00-19:50", "20:00-20:50"};

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final TherapistMapper therapistMapper;

    private final AppointmentMapper appointmentMapper;

    private final ConsultMessageMapper consultMessageMapper;

    public List<Map<String, Object>> list(String specialty, String mode, String keyword) {
        LambdaQueryWrapper<Therapist> wrapper = new LambdaQueryWrapper<Therapist>()
                .eq(Therapist::getDeleted, 0)
                .like(specialty != null && !specialty.isBlank() && !"全部".equals(specialty),
                        Therapist::getSpecialties, specialty)
                .like(mode != null && !mode.isBlank(), Therapist::getModes, mode)
                .like(keyword != null && !keyword.isBlank(), Therapist::getName, keyword)
                .orderByDesc(Therapist::getServiceCount);
        return therapistMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    public Map<String, Object> detail(Long id) {
        Therapist therapist = therapistMapper.selectById(id);
        if (therapist == null) {
            throw new BusinessException(404, "助眠师不存在");
        }
        Map<String, Object> vo = toVO(therapist);
        List<Map<String, Object>> schedule = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            LocalDate date = LocalDate.now().plusDays(i);
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", date.format(DATE_FMT));
            day.put("label", (date.getMonthValue()) + " 月 " + date.getDayOfMonth() + " 日");
            day.put("week", "周" + "一二三四五六日".charAt(date.getDayOfWeek().getValue() - 1));
            day.put("slots", List.of(SLOTS));
            schedule.add(day);
        }
        vo.put("schedule", schedule);
        vo.put("reviews", List.of(
                Map.of("name", "匿名用户", "score", 5, "content", "第一次尝试睡眠咨询，老师很耐心，给了可以马上执行的建议。"),
                Map.of("name", "晚风", "score", 5, "content", "按老师的方法调整了一周，夜醒次数明显少了。"),
                Map.of("name", "小行星", "score", 4, "content", "沟通舒服，方案不复杂，容易坚持。")));
        return vo;
    }

    @Transactional
    public Map<String, Object> createAppointment(Long therapistId, String date, String timeSlot, String mode, String remark) {
        Long userId = UserContext.requireUserId();
        Therapist therapist = therapistMapper.selectById(therapistId);
        if (therapist == null) {
            throw new BusinessException(404, "助眠师不存在");
        }
        if (date == null || timeSlot == null || timeSlot.isBlank()) {
            throw new BusinessException("请选择预约时间");
        }
        Appointment appointment = new Appointment();
        appointment.setAppointmentNo("AP" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        appointment.setUserId(userId);
        appointment.setTherapistId(therapistId);
        appointment.setAppointDate(LocalDate.parse(date));
        appointment.setTimeSlot(timeSlot);
        appointment.setMode(mode == null || mode.isBlank() ? "图文" : mode);
        appointment.setPrice(therapist.getPrice());
        appointment.setStatus("待确认");
        appointment.setRemark(remark);
        appointmentMapper.insert(appointment);
        ConsultMessage welcome = new ConsultMessage();
        welcome.setAppointmentId(appointment.getId());
        welcome.setSenderType("therapist");
        welcome.setSenderName(therapist.getName());
        welcome.setContent("你好，我是" + therapist.getName() + "。预约已收到，可以先把最近让你困扰的睡眠情况留言给我。");
        consultMessageMapper.insert(welcome);
        return appointmentVO(appointment, therapist);
    }

    public List<Map<String, Object>> myAppointments() {
        List<Appointment> appointments = appointmentMapper.selectList(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getUserId, UserContext.requireUserId())
                .orderByDesc(Appointment::getCreatedAt));
        return appointments.stream().map(item ->
                appointmentVO(item, therapistMapper.selectById(item.getTherapistId()))).collect(Collectors.toList());
    }

    public Map<String, Object> reschedule(Long id, String date, String timeSlot) {
        Appointment appointment = requireOwn(id);
        if (date == null || timeSlot == null) {
            throw new BusinessException("请选择新的时间");
        }
        appointment.setAppointDate(LocalDate.parse(date));
        appointment.setTimeSlot(timeSlot);
        appointment.setStatus("待确认");
        appointmentMapper.updateById(appointment);
        return appointmentVO(appointment, therapistMapper.selectById(appointment.getTherapistId()));
    }

    public void cancel(Long id) {
        Appointment appointment = requireOwn(id);
        appointment.setStatus("已取消");
        appointmentMapper.updateById(appointment);
    }

    public Map<String, Object> messages(Long appointmentId) {
        Appointment appointment = requireOwn(appointmentId);
        Therapist therapist = therapistMapper.selectById(appointment.getTherapistId());
        List<ConsultMessage> messages = consultMessageMapper.selectList(new LambdaQueryWrapper<ConsultMessage>()
                .eq(ConsultMessage::getAppointmentId, appointmentId)
                .orderByAsc(ConsultMessage::getCreatedAt));
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("appointment", appointmentVO(appointment, therapist));
        vo.put("messages", messages);
        return vo;
    }

    public ConsultMessage sendMessage(Long appointmentId, String content) {
        requireOwn(appointmentId);
        if (content == null || content.isBlank()) {
            throw new BusinessException("消息不能为空");
        }
        ConsultMessage message = new ConsultMessage();
        message.setAppointmentId(appointmentId);
        message.setSenderType("user");
        message.setSenderName("我");
        message.setContent(content);
        consultMessageMapper.insert(message);
        return message;
    }

    private Appointment requireOwn(Long id) {
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null || !appointment.getUserId().equals(UserContext.requireUserId())) {
            throw new BusinessException(404, "预约不存在");
        }
        return appointment;
    }

    private Map<String, Object> toVO(Therapist therapist) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", therapist.getId());
        vo.put("name", therapist.getName());
        vo.put("title", therapist.getTitle());
        vo.put("avatarColor", therapist.getAvatarColor());
        vo.put("avatarUrl", therapist.getAvatarUrl());
        vo.put("rating", therapist.getRating());
        vo.put("serviceCount", therapist.getServiceCount());
        vo.put("years", therapist.getYears());
        vo.put("specialties", therapist.getSpecialties());
        vo.put("modes", therapist.getModes());
        vo.put("price", therapist.getPrice());
        vo.put("intro", therapist.getIntro());
        vo.put("certificates", therapist.getCertificates());
        vo.put("available", therapist.getAvailable());
        return vo;
    }

    private Map<String, Object> appointmentVO(Appointment appointment, Therapist therapist) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", appointment.getId());
        vo.put("appointmentNo", appointment.getAppointmentNo());
        vo.put("therapistId", appointment.getTherapistId());
        vo.put("therapistName", therapist == null ? "助眠师" : therapist.getName());
        vo.put("therapistTitle", therapist == null ? "" : therapist.getTitle());
        vo.put("avatarColor", therapist == null ? "" : therapist.getAvatarColor());
        vo.put("date", appointment.getAppointDate());
        vo.put("dateLabel", appointment.getAppointDate().getMonthValue() + " 月 "
                + appointment.getAppointDate().getDayOfMonth() + " 日");
        vo.put("timeSlot", appointment.getTimeSlot());
        vo.put("mode", appointment.getMode());
        vo.put("price", appointment.getPrice() == null ? BigDecimal.ZERO : appointment.getPrice());
        vo.put("status", appointment.getStatus());
        vo.put("remark", appointment.getRemark());
        vo.put("createdAt", appointment.getCreatedAt());
        return vo;
    }
}
