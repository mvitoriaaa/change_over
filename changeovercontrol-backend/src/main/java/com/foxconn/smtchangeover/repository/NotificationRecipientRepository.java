package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.model.NotificationRecipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, Long> {

    @Query("""
            SELECT r FROM NotificationRecipient r
            JOIN FETCH r.notification n
            JOIN FETCH n.type
            JOIN FETCH r.employee
            WHERE r.status = :status
            AND r.nextRetryAt IS NOT NULL
            AND r.nextRetryAt <= :now
            """)
    List<NotificationRecipient> findPendingRetries(
            @Param("status") NotificationRecipientStatus status,
            @Param("now") LocalDateTime now
    );

    List<NotificationRecipient> findByNotificationId(Long notificationId);

    @Query("""
            SELECT r FROM NotificationRecipient r
            JOIN r.notification n
            JOIN r.employee e
            WHERE n.contextType = :contextType
            AND n.contextId = :contextId
            AND e.registrationNumber = :employeeId
            """)
    List<NotificationRecipient> findByContextAndEmployee(
            @Param("contextType") NotificationContextType contextType,
            @Param("contextId") Long contextId,
            @Param("employeeId") String employeeId
    );

    @Query("""
            SELECT r FROM NotificationRecipient r
            JOIN r.notification n
            JOIN r.employee e
            WHERE n.contextType = :contextType
            AND n.contextId = :contextId
            AND e.registrationNumber IN :employeeIds
            """)
    List<NotificationRecipient> findByContextAndEmployees(
            @Param("contextType") NotificationContextType contextType,
            @Param("contextId") Long contextId,
            @Param("employeeIds") List<String> employeeIds
    );

    // -------------------------------------------------------------------------
    // In-app push notification queries
    // -------------------------------------------------------------------------

    @Query("""
            SELECT COUNT(r) FROM NotificationRecipient r
            JOIN r.notification n
            WHERE r.employee.registrationNumber = :regNum
            AND n.sendInApp = true
            AND r.readAt IS NULL
            """)
    long countUnreadInApp(@Param("regNum") String registrationNumber);

    @Query("""
            SELECT r FROM NotificationRecipient r
            JOIN FETCH r.notification n
            LEFT JOIN FETCH r.messages
            WHERE r.employee.registrationNumber = :regNum
            AND n.sendInApp = true
            ORDER BY r.createdAt DESC
            """)
    List<NotificationRecipient> findInAppByEmployee(@Param("regNum") String registrationNumber);

    @Query("""
            SELECT r FROM NotificationRecipient r
            JOIN FETCH r.notification n
            LEFT JOIN FETCH r.messages
            WHERE r.employee.registrationNumber = :regNum
            AND n.sendInApp = true
            AND r.readAt IS NULL
            ORDER BY r.createdAt DESC
            """)
    List<NotificationRecipient> findRecentUnreadInApp(@Param("regNum") String registrationNumber, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE NotificationRecipient r
            SET r.readAt = :now
            WHERE r.employee.registrationNumber = :regNum
            AND r.notification.sendInApp = true
            AND r.readAt IS NULL
            """)
    int markAllInAppAsRead(@Param("regNum") String registrationNumber, @Param("now") LocalDateTime now);
}
