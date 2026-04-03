package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.entity.Notification;
import com.hospital.entity.NotificationLog;
import com.hospital.entity.NotificationStatus;
import com.hospital.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin/notifications")
public class AdminNotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/list")
    public ApiResponse<Page<Notification>> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long appointmentId) {
        
        log.info("管理员查询通知列表: page={}, size={}, status={}, userId={}, appointmentId={}", 
                page, size, status, userId, appointmentId);
        
        Sort sort = Sort.by(sortDirection.equalsIgnoreCase("desc") ? 
                Sort.Direction.DESC : Sort.Direction.ASC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Notification> notifications = notificationService.getNotifications(pageable, status, userId, appointmentId);
        
        return ApiResponse.success(notifications);
    }

    @GetMapping("/{id}")
    public ApiResponse<Notification> getNotificationDetail(@PathVariable Long id) {
        log.info("管理员查询通知详情: {}", id);
        
        Notification notification = notificationService.getNotificationById(id);
        
        return ApiResponse.success(notification);
    }

    @GetMapping("/logs")
    public ApiResponse<Page<NotificationLog>> getNotificationLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            @RequestParam(required = false) Long notificationId,
            @RequestParam(required = false) Long appointmentId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        
        log.info("管理员查询通知日志: page={}, size={}, notificationId={}, appointmentId={}, userId={}", 
                page, size, notificationId, appointmentId, userId);
        
        Sort sort = Sort.by(sortDirection.equalsIgnoreCase("desc") ? 
                Sort.Direction.DESC : Sort.Direction.ASC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<NotificationLog> logs = notificationService.getNotificationLogs(
                pageable, notificationId, appointmentId, userId, startTime, endTime);
        
        return ApiResponse.success(logs);
    }

    @GetMapping("/failed")
    public ApiResponse<List<Notification>> getFailedNotifications() {
        log.info("管理员查询失败通知列表");
        
        List<Notification> failedNotifications = notificationService.getFailedNotifications();
        
        return ApiResponse.success(failedNotifications);
    }

    @PostMapping("/retry/{id}")
    public ApiResponse<String> retryNotification(@PathVariable Long id, @RequestParam Long operatorId, @RequestParam String operatorName) {
        log.info("管理员重试通知: {}, 操作员: {} ({})", id, operatorName, operatorId);
        
        notificationService.retryNotification(id, operatorId, operatorName);
        
        return ApiResponse.success("通知重试已安排");
    }

    @PostMapping("/retry-all")
    public ApiResponse<Map<String, Object>> retryAllFailedNotifications(@RequestParam Long operatorId, @RequestParam String operatorName) {
        log.info("管理员批量重试失败通知, 操作员: {} ({})", operatorName, operatorId);
        
        int count = notificationService.retryAllFailedNotifications(operatorId, operatorName);
        
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        result.put("message", "已安排重试 " + count + " 个失败通知");
        
        return ApiResponse.success(result);
    }

    @PostMapping("/cancel/{id}")
    public ApiResponse<String> cancelNotification(@PathVariable Long id, @RequestParam Long operatorId, @RequestParam String operatorName) {
        log.info("管理员取消通知: {}, 操作员: {} ({})", id, operatorName, operatorId);
        
        notificationService.cancelNotification(id, operatorId, operatorName);
        
        return ApiResponse.success("通知已取消");
    }

    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> getStatistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        
        log.info("管理员查询通知统计: startTime={}, endTime={}", startTime, endTime);
        
        Map<String, Object> statistics = notificationService.getStatistics(startTime, endTime);
        
        return ApiResponse.success(statistics);
    }
}