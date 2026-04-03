package com.hospital.service;

import com.hospital.entity.Appointment;
import com.hospital.repository.AppointmentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private NotificationService notificationService;

    @Transactional
    public Appointment createAppointment(Appointment appointment) {
        log.info("创建预约: 用户ID: {}, 医生ID: {}, 预约时间: {}", 
                appointment.getUserId(), appointment.getDoctorId(), appointment.getAppointmentTime());
        
        appointment.setStatus("CONFIRMED");
        appointment.setCreatedTime(LocalDateTime.now());
        appointment.setUpdatedTime(LocalDateTime.now());
        
        Appointment savedAppointment = appointmentRepository.save(appointment);
        
        log.info("预约创建成功: {}", savedAppointment.getId());
        
        notificationService.sendAllNotificationsAfterAppointment(savedAppointment.getId());
        
        return savedAppointment;
    }

    @Transactional
    public Appointment updateAppointment(Long id, Appointment appointment) {
        log.info("更新预约: {}", id);
        
        Appointment existingAppointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));
        
        existingAppointment.setDoctorId(appointment.getDoctorId());
        existingAppointment.setAppointmentTime(appointment.getAppointmentTime());
        existingAppointment.setUpdatedTime(LocalDateTime.now());
        
        return appointmentRepository.save(existingAppointment);
    }

    @Transactional
    public void cancelAppointment(Long id) {
        log.info("取消预约: {}", id);
        
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));
        
        appointment.setStatus("CANCELLED");
        appointment.setUpdatedTime(LocalDateTime.now());
        
        appointmentRepository.save(appointment);
        
        log.info("预约已取消: {}", id);
    }

    public Appointment getAppointmentById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));
    }
}