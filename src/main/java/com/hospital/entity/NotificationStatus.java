package com.hospital.entity;

public enum NotificationStatus {
    PENDING("待发送"),
    SENT("已发送"),
    RECEIVED("已接收"),
    FAILED("发送失败"),
    RETRYING("重试中"),
    CANCELLED("已取消");
    
    private final String description;
    
    NotificationStatus(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}