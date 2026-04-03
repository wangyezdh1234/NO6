package com.hospital.service;

public interface EmailService {
    boolean sendEmail(String to, String subject, String content);
}