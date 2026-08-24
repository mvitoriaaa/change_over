package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationChannel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

public class NotificationRecipientMessageDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private NotificationChannel channel;
        private String languageCode;
        private String subject;
        private String message;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationRecipientMessageRequest")
    public static class Request extends Base {
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationRecipientMessageResponse")
    public static class Response extends Base {
        private Long id;
    }
}
