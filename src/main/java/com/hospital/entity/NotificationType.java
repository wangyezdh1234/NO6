package com.hospital.entity;

public enum NotificationType {
    APPOINTMENT_SUCCESS("预约成功通知"),
    APPOINTMENT_REMINDER_24H("就诊前24小时提醒"),
    APPOINTMENT_REMINDER_2H("就诊前2小时提醒"),
    APPOINTMENT_REMINDER_30MIN("就诊前30分钟提醒"),
    APPOINTMENT_CANCEL("预约取消通知"),
    APPOINTMENT_CHANGE("预约变更通知");
    
    private final String description;
    
    NotificationType(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}