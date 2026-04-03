package com.hospital.service.impl;

import com.hospital.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    @Override
    public boolean sendEmail(String to, String subject, String content) {
        try {
            log.info("发送邮件到: {}, 主题: {}, 内容: {}", to, subject, content);
            
            Thread.sleep(100);
            
            boolean success = Math.random() > 0.1;
            
            if (success) {
                log.info("邮件发送成功: {}", to);
                return true;
            } else {
                log.error("邮件发送失败: {}", to);
                return false;
            }
        } catch (Exception e) {
            log.error("邮件发送异常: {}", e.getMessage());
            return false;
        }
    }
}