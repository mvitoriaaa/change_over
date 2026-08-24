package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.NotificationCleanupStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

public class NotificationCleanupLogDTO {

    @Schema(name = "NotificationCleanupLogResponse")
    @Data
    @Builder
    public static class Response {
        private Long id;
        private LocalDateTime executedAt;
        private LocalDateTime cutoffDate;
        private Integer retentionDays;
        private Integer batchSize;
        private Integer removedCount;
        private NotificationCleanupStatus status;
        private String errorMessage;
    }
}
