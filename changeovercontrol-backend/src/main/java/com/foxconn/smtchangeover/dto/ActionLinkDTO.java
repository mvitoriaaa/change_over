package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

public class ActionLinkDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "ActionLinkResponse")
    public static class Response {
        private Long id;
        private String token;
        private NotificationContextType contextType;
        private Long contextId;
        private LocalDateTime expiresAt;
        private LocalDateTime usedAt;
        private LocalDateTime createdAt;
    }
}
