package com.hospital.service;

import com.hospital.entity.Appointment;
import com.hospital.entity.Notification;
import com.hospital.entity.NotificationLog;
import com.hospital.entity.NotificationStatus;
import com.hospital.entity.NotificationType;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.NotificationLogRepository;
import com.hospital.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationLogRepository notificationLogRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private SmsService smsService;

    @Autowired
    private EmailService emailService;

    @Transactional
    public void sendAllNotificationsAfterAppointment(Long appointmentId) {
        log.info("开始为预约ID: {} 发送所有通知", appointmentId);
        
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("预约不存在"));
        
        List<Notification> notifications = createAllNotifications(appointment);
        
        for (Notification notification : notifications) {
            sendNotification(notification);
        }
        
        log.info("预约ID: {} 的所有通知发送完成", appointmentId);
    }

    private List<Notification> createAllNotifications(Appointment appointment) {
        List<Notification> notifications = new ArrayList<>();
        
        LocalDateTime appointmentTime = appointment.getAppointmentTime();
        
        Notification successNotification = createNotification(
                appointment,
                NotificationType.APPOINTMENT_SUCCESS,
                generateContent(NotificationType.APPOINTMENT_SUCCESS, appointment),
                LocalDateTime.now()
        );
        notifications.add(successNotification);
        
        Notification reminder24h = createNotification(
                appointment,
                NotificationType.APPOINTMENT_REMINDER_24H,
                generateContent(NotificationType.APPOINTMENT_REMINDER_24H, appointment),
                appointmentTime.minusHours(24)
        );
        notifications.add(reminder24h);
        
        Notification reminder2h = createNotification(
                appointment,
                NotificationType.APPOINTMENT_REMINDER_2H,
                generateContent(NotificationType.APPOINTMENT_REMINDER_2H, appointment),
                appointmentTime.minusHours(2)
        );
        notifications.add(reminder2h);
        
        Notification reminder30min = createNotification(
                appointment,
                NotificationType.APPOINTMENT_REMINDER_30MIN,
                generateContent(NotificationType.APPOINTMENT_REMINDER_30MIN, appointment),
                appointmentTime.minusMinutes(30)
        );
        notifications.add(reminder30min);
        
        return notificationRepository.saveAll(notifications);
    }

    private Notification createNotification(Appointment appointment, 
                                           NotificationType type, 
                                           String content, 
                                           LocalDateTime sendTime) {
        Notification notification = new Notification();
        notification.setAppointmentId(appointment.getId());
        notification.setUserId(appointment.getUserId());
        notification.setNotificationType(type);
        notification.setContent(content);
        notification.setStatus(NotificationStatus.PENDING);
        notification.setSendTime(sendTime);
        notification.setRetryCount(0);
        notification.setMaxRetry(3);
        return notification;
    }

    private String generateContent(NotificationType type, Appointment appointment) {
        LocalDateTime time = appointment.getAppointmentTime();
        String dateStr = time.toLocalDate().toString();
        String timeStr = time.toLocalTime().toString();
        
        switch (type) {
            case APPOINTMENT_SUCCESS:
                return String.format("预约成功通知：您已成功预约%s %s的就诊，请准时到达。", dateStr, timeStr);
            case APPOINTMENT_REMINDER_24H:
                return String.format("就诊提醒：您预约的%s %s就诊将在24小时后开始，请做好准备。", dateStr, timeStr);
            case APPOINTMENT_REMINDER_2H:
                return String.format("就诊提醒：您预约的%s %s就诊将在2小时后开始，请尽快前往医院。", dateStr, timeStr);
            case APPOINTMENT_REMINDER_30MIN:
                return String.format("就诊提醒：您预约的%s %s就诊将在30分钟后开始，请立即前往就诊科室。", dateStr, timeStr);
            default:
                return "医院就诊通知";
        }
    }

    @Transactional
    public void sendNotification(Notification notification) {
        log.info("开始发送通知: {}", notification.getId());
        
        try {
            boolean smsSuccess = sendSmsNotification(notification);
            boolean emailSuccess = sendEmailNotification(notification);
            
            if (smsSuccess || emailSuccess) {
                notification.setStatus(NotificationStatus.SENT);
                notification.setSendTime(LocalDateTime.now());
                notificationRepository.save(notification);
                
                logNotification(notification, NotificationStatus.SENT, null);
                log.info("通知发送成功: {}", notification.getId());
            } else {
                handleNotificationFailure(notification, "短信和邮件发送均失败");
            }
        } catch (Exception e) {
            handleNotificationFailure(notification, e.getMessage());
        }
    }

    private boolean sendSmsNotification(Notification notification) {
        try {
            if (notification.getUserPhone() != null && !notification.getUserPhone().isEmpty()) {
                boolean success = smsService.sendSms(notification.getUserPhone(), notification.getContent());
                if (success) {
                    log.info("短信发送成功: {}", notification.getUserPhone());
                    return true;
                }
            }
        } catch (Exception e) {
            log.error("短信发送失败: {}", e.getMessage());
        }
        return false;
    }

    private boolean sendEmailNotification(Notification notification) {
        try {
            if (notification.getUserEmail() != null && !notification.getUserEmail().isEmpty()) {
                boolean success = emailService.sendEmail(notification.getUserEmail(), 
                        "医院就诊通知", notification.getContent());
                if (success) {
                    log.info("邮件发送成功: {}", notification.getUserEmail());
                    return true;
                }
            }
        } catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage());
        }
        return false;
    }

    @Transactional
    public void handleNotificationFailure(Notification notification, String errorMessage) {
        notification.setStatus(NotificationStatus.FAILED);
        notification.setErrorMessage(errorMessage);
        notification.setRetryCount(notification.getRetryCount() + 1);
        notificationRepository.save(notification);
        
        logNotification(notification, NotificationStatus.FAILED, errorMessage);
        log.error("通知发送失败: {}, 错误: {}", notification.getId(), errorMessage);
        
        if (notification.getRetryCount() < notification.getMaxRetry()) {
            scheduleRetry(notification);
        }
    }

    @Transactional
    public void scheduleRetry(Notification notification) {
        notification.setStatus(NotificationStatus.RETRYING);
        notificationRepository.save(notification);
        
        log.info("安排重试通知: {}, 重试次数: {}/{}", 
                notification.getId(), notification.getRetryCount(), notification.getMaxRetry());
    }

    @Transactional
    public void retryFailedNotifications() {
        List<Notification> failedNotifications = notificationRepository
                .findFailedNotificationsForRetry(NotificationStatus.FAILED);
        
        log.info("发现 {} 个失败的通知需要重试", failedNotifications.size());
        
        for (Notification notification : failedNotifications) {
            sendNotification(notification);
        }
    }

    @Transactional
    public void markAsReceived(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在"));
        
        notification.setStatus(NotificationStatus.RECEIVED);
        notification.setReceiveTime(LocalDateTime.now());
        notificationRepository.save(notification);
        
        logNotification(notification, NotificationStatus.RECEIVED, null);
        log.info("通知已标记为已接收: {}", notificationId);
    }

    private void logNotification(Notification notification, NotificationStatus status, String errorMessage) {
        NotificationLog log = new NotificationLog();
        log.setNotificationId(notification.getId());
        log.setAppointmentId(notification.getAppointmentId());
        log.setUserId(notification.getUserId());
        log.setNotificationType(notification.getNotificationType());
        log.setStatus(status);
        log.setContent(notification.getContent());
        log.setErrorMessage(errorMessage);
        log.setRetryCount(notification.getRetryCount());
        log.setOperationType("AUTO");
        
        notificationLogRepository.save(log);
    }

    public List<Notification> getNotificationsByUserId(Long userId) {
        return notificationRepository.findByUserId(userId);
    }

    public List<Notification> getNotificationsByAppointmentId(Long appointmentId) {
        return notificationRepository.findByAppointmentId(appointmentId);
    }

    public Notification getNotificationById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("通知不存在"));
    }

    public Page<Notification> getNotifications(Pageable pageable, NotificationStatus status, 
                                               Long userId, Long appointmentId) {
        Specification<Notification> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            
            if (appointmentId != null) {
                predicates.add(cb.equal(root.get("appointmentId"), appointmentId));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        
        return notificationRepository.findAll(spec, pageable);
    }

    public Page<NotificationLog> getNotificationLogs(Pageable pageable, Long notificationId, 
                                                      Long appointmentId, Long userId, 
                                                      LocalDateTime startTime, LocalDateTime endTime) {
        Specification<NotificationLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (notificationId != null) {
                predicates.add(cb.equal(root.get("notificationId"), notificationId));
            }
            
            if (appointmentId != null) {
                predicates.add(cb.equal(root.get("appointmentId"), appointmentId));
            }
            
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            
            if (startTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdTime"), startTime));
            }
            
            if (endTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdTime"), endTime));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        
        return notificationLogRepository.findAll(spec, pageable);
    }

    public List<Notification> getFailedNotifications() {
        return notificationRepository.findByStatus(NotificationStatus.FAILED);
    }

    @Transactional
    public void retryNotification(Long id, Long operatorId, String operatorName) {
        Notification notification = getNotificationById(id);
        
        notification.setRetryCount(0);
        notification.setStatus(NotificationStatus.PENDING);
        notification.setErrorMessage(null);
        notificationRepository.save(notification);
        
        logManualOperation(notification, "RETRY", operatorId, operatorName, "管理员手动重试");
        
        sendNotification(notification);
    }

    @Transactional
    public int retryAllFailedNotifications(Long operatorId, String operatorName) {
        List<Notification> failedNotifications = getFailedNotifications();
        
        int count = 0;
        for (Notification notification : failedNotifications) {
            retryNotification(notification.getId(), operatorId, operatorName);
            count++;
        }
        
        return count;
    }

    @Transactional
    public void cancelNotification(Long id, Long operatorId, String operatorName) {
        Notification notification = getNotificationById(id);
        
        notification.setStatus(NotificationStatus.CANCELLED);
        notificationRepository.save(notification);
        
        logManualOperation(notification, "CANCEL", operatorId, operatorName, "管理员手动取消");
        
        log.info("通知已取消: {}", id);
    }

    private void logManualOperation(Notification notification, String operationType, 
                                   Long operatorId, String operatorName, String remark) {
        NotificationLog log = new NotificationLog();
        log.setNotificationId(notification.getId());
        log.setAppointmentId(notification.getAppointmentId());
        log.setUserId(notification.getUserId());
        log.setNotificationType(notification.getNotificationType());
        log.setStatus(notification.getStatus());
        log.setContent(notification.getContent());
        log.setRetryCount(notification.getRetryCount());
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setOperationType(operationType);
        log.setRemark(remark);
        
        notificationLogRepository.save(log);
    }

    public Map<String, Object> getStatistics(LocalDateTime startTime, LocalDateTime endTime) {
        Map<String, Object> statistics = new HashMap<>();
        
        List<Notification> allNotifications = notificationRepository.findAll();
        
        if (startTime != null && endTime != null) {
            allNotifications = notificationRepository.findAll().stream()
                    .filter(n -> n.getCreatedTime() != null)
                    .filter(n -> !n.getCreatedTime().isBefore(startTime))
                    .filter(n -> !n.getCreatedTime().isAfter(endTime))
                    .collect(java.util.stream.Collectors.toList());
        }
        
        long total = allNotifications.size();
        long sent = allNotifications.stream()
                .filter(n -> n.getStatus() == NotificationStatus.SENT)
                .count();
        long received = allNotifications.stream()
                .filter(n -> n.getStatus() == NotificationStatus.RECEIVED)
                .count();
        long failed = allNotifications.stream()
                .filter(n -> n.getStatus() == NotificationStatus.FAILED)
                .count();
        long pending = allNotifications.stream()
                .filter(n -> n.getStatus() == NotificationStatus.PENDING)
                .count();
        long retrying = allNotifications.stream()
                .filter(n -> n.getStatus() == NotificationStatus.RETRYING)
                .count();
        
        statistics.put("total", total);
        statistics.put("sent", sent);
        statistics.put("received", received);
        statistics.put("failed", failed);
        statistics.put("pending", pending);
        statistics.put("retrying", retrying);
        statistics.put("successRate", total > 0 ? (double) (sent + received) / total * 100 : 0);
        
        return statistics;
    }
}