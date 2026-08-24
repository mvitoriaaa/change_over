package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

public class InAppNotificationDTO {

    @Data
    @Builder
    @Schema(name = "InAppNotificationResponse")
    public static class Response {
        private Long recipientId;
        private Long notificationId;
        private NotificationContextType contextType;
        private Long contextId;
        private String subject;
        private String message;
        private String messageEn;
        private String subjectEn;
        private LocalDateTime readAt;
        private LocalDateTime createdAt;
    }

    /**
     * Payload enviado via WebSocket (/user/queue/notifications) quando o usuário está online.
     * Compartilha a mesma estrutura de Response para simplificar o cliente.
     */
    @Data
    @Builder
    @Schema(name = "InAppPushPayload")
    public static class PushPayload {
        private Long recipientId;
        private NotificationContextType contextType;
        private Long contextId;
        private String subject;
        private String message;
        private String messageEn;
        private String subjectEn;
        private LocalDateTime createdAt;
    }
}
