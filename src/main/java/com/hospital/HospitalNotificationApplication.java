package com.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HospitalNotificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(HospitalNotificationApplication.class, args);
        System.out.println("医院管理系统通知模块启动成功！");
    }
}