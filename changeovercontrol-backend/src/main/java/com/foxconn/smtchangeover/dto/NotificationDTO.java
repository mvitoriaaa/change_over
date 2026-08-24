package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

public class NotificationDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private Long typeId;
        private NotificationContextType contextType;
        private Long contextId;
        private String actionUrlTemplate;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationRequest")
    public static class Request extends Base {
        private String triggeredByEmployeeId;
        @lombok.Builder.Default
        private boolean invalidateLinkOnOpen = true;
        @lombok.Builder.Default
        private boolean sendEmail = true;
        @lombok.Builder.Default
        private boolean sendInApp = true;
        private List<NotificationRecipientDTO.Request> recipients;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationResponse")
    public static class Response extends Base {
        private Long id;
        private String triggeredByEmployeeId;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String createdBy;
        private String updatedBy;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationResponseWithRecipients")
    public static class ResponseWithRecipients extends Response {
        private List<NotificationRecipientDTO.Response> recipients;
    }
}