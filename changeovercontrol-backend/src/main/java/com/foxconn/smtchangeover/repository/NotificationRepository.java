package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends
        JpaRepository<Notification, Long>,
        JpaSpecificationExecutor<Notification> {

    List<Notification> findByContextTypeAndContextId(NotificationContextType contextType, Long contextId);

    @Query("""
            SELECT n FROM Notification n
            LEFT JOIN FETCH n.recipients r
            LEFT JOIN FETCH r.employee
            WHERE n.id = :id
            """)
    Optional<Notification> findByIdWithRecipients(@Param("id") Long id);

    /**
     * Notificações elegíveis para limpeza por retenção: criadas antes do cutoff,
     * com ao menos um recipient lido e nenhum recipient não lido. Notificações
     * com qualquer recipient não lido nunca são elegíveis por esta regra.
     */
    @Query("""
            SELECT n.id FROM Notification n
            WHERE n.createdAt < :cutoff
              AND EXISTS (
                  SELECT 1 FROM NotificationRecipient readRecipient
                  WHERE readRecipient.notification = n AND readRecipient.readAt IS NOT NULL
              )
              AND NOT EXISTS (
                  SELECT 1 FROM NotificationRecipient unreadRecipient
                  WHERE unreadRecipient.notification = n AND unreadRecipient.readAt IS NULL
              )
            ORDER BY n.id
            """)
    List<Long> findExpiredReadNotificationIds(@Param("cutoff") LocalDateTime cutoff, Pageable pageable);

    @Modifying
    @Query("""
            DELETE FROM ActionLink al WHERE al.recipient.id IN (
                SELECT r.id FROM NotificationRecipient r WHERE r.notification.id IN :notificationIds
            )
            """)
    int deleteActionLinksByNotificationIds(@Param("notificationIds") List<Long> notificationIds);

    @Modifying
    @Query("""
            DELETE FROM NotificationDelivey d WHERE d.recipient.id IN (
                SELECT r.id FROM NotificationRecipient r WHERE r.notification.id IN :notificationIds
            )
            """)
    int deleteDeliveriesByNotificationIds(@Param("notificationIds") List<Long> notificationIds);

    @Modifying
    @Query("""
            DELETE FROM NotificationRecipientMessage m WHERE m.notificationRecipient.id IN (
                SELECT r.id FROM NotificationRecipient r WHERE r.notification.id IN :notificationIds
            )
            """)
    int deleteRecipientMessagesByNotificationIds(@Param("notificationIds") List<Long> notificationIds);

    @Modifying
    @Query("DELETE FROM NotificationRecipient r WHERE r.notification.id IN :notificationIds")
    int deleteRecipientsByNotificationIds(@Param("notificationIds") List<Long> notificationIds);

    @Modifying
    @Query(value = """
            IF OBJECT_ID('notification_recipient_group', 'U') IS NOT NULL
                DELETE FROM notification_recipient_group WHERE notification_id IN :notificationIds
            """, nativeQuery = true)
    void deleteRecipientGroupsByNotificationIds(@Param("notificationIds") List<Long> notificationIds);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.id IN :notificationIds")
    int deleteNotificationsByIds(@Param("notificationIds") List<Long> notificationIds);
}
