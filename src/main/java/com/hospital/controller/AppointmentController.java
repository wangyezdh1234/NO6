package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.entity.Appointment;
import com.hospital.entity.Notification;
import com.hospital.service.AppointmentService;
import com.hospital.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private NotificationService notificationService;

    @PostMapping
    public ApiResponse<Appointment> createAppointment(@RequestBody Appointment appointment) {
        log.info("创建预约: {}", appointment);
        Appointment created = appointmentService.createAppointment(appointment);
        return ApiResponse.success("预约创建成功，通知已发送", created);
    }

    @PutMapping("/{id}")
    public ApiResponse<Appointment> updateAppointment(@PathVariable Long id, @RequestBody Appointment appointment) {
        log.info("更新预约: {}", id);
        Appointment updated = appointmentService.updateAppointment(id, appointment);
        return ApiResponse.success("预约更新成功", updated);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> cancelAppointment(@PathVariable Long id) {
        log.info("取消预约: {}", id);
        appointmentService.cancelAppointment(id);
        return ApiResponse.success("预约已取消");
    }

    @GetMapping("/{id}")
    public ApiResponse<Appointment> getAppointment(@PathVariable Long id) {
        Appointment appointment = appointmentService.getAppointmentById(id);
        return ApiResponse.success(appointment);
    }

    @GetMapping("/{id}/notifications")
    public ApiResponse<List<Notification>> getAppointmentNotifications(@PathVariable Long id) {
        List<Notification> notifications = notificationService.getNotificationsByAppointmentId(id);
        return ApiResponse.success(notifications);
    }

    @PostMapping("/notifications/{notificationId}/receive")
    public ApiResponse<String> markNotificationAsReceived(@PathVariable Long notificationId) {
        log.info("标记通知为已接收: {}", notificationId);
        notificationService.markAsReceived(notificationId);
        return ApiResponse.success("通知已标记为已接收");
    }
}