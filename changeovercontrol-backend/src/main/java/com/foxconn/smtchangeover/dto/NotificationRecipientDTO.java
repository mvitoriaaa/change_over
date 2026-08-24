package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

public class NotificationRecipientDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private String employeeId;
        private UserResponsibility role;
        private boolean requiresAck;
        @lombok.Builder.Default
        private boolean showActionButton = true;
        private Integer retryIntervalHours;
        private Integer maxRetries;
        private Integer escalationLevel;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationRecipientRequest")
    public static class Request extends Base {
        private List<NotificationChannel> channels;
        private List<NotificationRecipientMessageDTO.Request> messages;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationRecipientResponse")
    public static class Response extends Base {
        private Long id;
        private NotificationRecipientStatus status;
        private LocalDateTime nextRetryAt;
        private LocalDateTime lastSentAt;
        private Integer retryCount;
        private LocalDateTime responseAt;
        private String responseType;
        private LocalDateTime readAt;
        private LocalDateTime createdAt;
        private List<NotificationDeliveryDTO.Response> deliveries;
        private List<NotificationRecipientMessageDTO.Response> messages;
    }
}
