package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationDeliveryStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

public class NotificationDeliveryDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationDeliveryResponse")
    public static class Response {
        private Long id;
        private NotificationChannel channel;
        private NotificationDeliveryStatus status;
        private LocalDateTime sentAt;
        private LocalDateTime createdAt;
    }
}
