package com.hospital.service.impl;

import com.hospital.service.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SmsServiceImpl implements SmsService {

    @Override
    public boolean sendSms(String phone, String content) {
        try {
            log.info("发送短信到: {}, 内容: {}", phone, content);
            
            Thread.sleep(100);
            
            boolean success = Math.random() > 0.1;
            
            if (success) {
                log.info("短信发送成功: {}", phone);
                return true;
            } else {
                log.error("短信发送失败: {}", phone);
                return false;
            }
        } catch (Exception e) {
            log.error("短信发送异常: {}", e.getMessage());
            return false;
        }
    }
}