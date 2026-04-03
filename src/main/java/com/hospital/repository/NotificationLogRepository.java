package com.hospital.repository;

import com.hospital.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    
    List<NotificationLog> findByNotificationId(Long notificationId);
    
    List<NotificationLog> findByAppointmentId(Long appointmentId);
    
    List<NotificationLog> findByUserId(Long userId);
    
    @Query("SELECT n FROM NotificationLog n WHERE n.createdTime BETWEEN :startTime AND :endTime")
    List<NotificationLog> findByCreatedTimeBetween(@Param("startTime") LocalDateTime startTime, 
                                                   @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT n FROM NotificationLog n WHERE n.status = 'FAILED' ORDER BY n.createdTime DESC")
    List<NotificationLog> findFailedLogs();
}