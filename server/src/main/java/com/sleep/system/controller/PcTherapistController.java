package com.sleep.system.controller;

import com.sleep.system.common.Result;
import com.sleep.system.entity.ConsultMessage;
import com.sleep.system.service.TherapistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端 PC：助眠师、预约与咨询
 */
@RestController
@RequestMapping("/api/pc")
@RequiredArgsConstructor
public class PcTherapistController {

    private final TherapistService therapistService;

    public record AppointmentBody(Long therapistId, String date, String timeSlot, String mode, String remark) {
    }

    public record RescheduleBody(String date, String timeSlot) {
    }

    public record MessageBody(String content) {
    }

    @GetMapping("/therapists")
    public Result<List<Map<String, Object>>> therapists(@RequestParam(required = false) String specialty,
                                                        @RequestParam(required = false) String mode,
                                                        @RequestParam(required = false) String keyword) {
        return Result.success(therapistService.list(specialty, mode, keyword));
    }

    @GetMapping("/therapists/{id}")
    public Result<Map<String, Object>> therapist(@PathVariable Long id) {
        return Result.success(therapistService.detail(id));
    }

    @GetMapping("/appointments")
    public Result<List<Map<String, Object>>> appointments() {
        return Result.success(therapistService.myAppointments());
    }

    @PostMapping("/appointments")
    public Result<Map<String, Object>> create(@RequestBody AppointmentBody body) {
        return Result.success(therapistService.createAppointment(body.therapistId(), body.date(),
                body.timeSlot(), body.mode(), body.remark()));
    }

    @PutMapping("/appointments/{id}/reschedule")
    public Result<Map<String, Object>> reschedule(@PathVariable Long id, @RequestBody RescheduleBody body) {
        return Result.success(therapistService.reschedule(id, body.date(), body.timeSlot()));
    }

    @PostMapping("/appointments/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        therapistService.cancel(id);
        return Result.success();
    }

    @GetMapping("/appointments/{id}/messages")
    public Result<Map<String, Object>> messages(@PathVariable Long id) {
        return Result.success(therapistService.messages(id));
    }

    @PostMapping("/appointments/{id}/messages")
    public Result<ConsultMessage> send(@PathVariable Long id, @RequestBody MessageBody body) {
        return Result.success(therapistService.sendMessage(id, body.content()));
    }
}
