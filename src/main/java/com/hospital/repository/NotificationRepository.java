package com.hospital.repository;

import com.hospital.entity.Notification;
import com.hospital.entity.NotificationStatus;
import com.hospital.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    List<Notification> findByAppointmentId(Long appointmentId);
    
    List<Notification> findByUserId(Long userId);
    
    List<Notification> findByStatus(NotificationStatus status);
    
    List<Notification> findByNotificationType(NotificationType notificationType);
    
    @Query("SELECT n FROM Notification n WHERE n.status = :status AND n.retryCount < n.maxRetry")
    List<Notification> findFailedNotificationsForRetry(@Param("status") NotificationStatus status);
    
    @Query("SELECT n FROM Notification n WHERE n.status = :status AND n.sendTime < :time")
    List<Notification> findPendingNotificationsBeforeTime(@Param("status") NotificationStatus status, 
                                                          @Param("time") LocalDateTime time);
    
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.appointmentId = :appointmentId AND n.status = :status")
    Integer countByAppointmentIdAndStatus(@Param("appointmentId") Long appointmentId, 
                                          @Param("status") NotificationStatus status);
}