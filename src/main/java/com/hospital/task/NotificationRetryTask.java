package com.hospital.task;

import com.hospital.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationRetryTask {

    @Autowired
    private NotificationService notificationService;

    @Scheduled(fixedRate = 300000)
    public void retryFailedNotifications() {
        log.info("开始执行失败通知重试任务");
        
        try {
            notificationService.retryFailedNotifications();
            log.info("失败通知重试任务执行完成");
        } catch (Exception e) {
            log.error("失败通知重试任务执行异常: {}", e.getMessage(), e);
        }
    }
}