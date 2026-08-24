package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

public class NotificationTypeDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private String code;
        private String description;
        private Integer defaultRetryIntervalHours;
        private Integer defaultMaxRetries;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationTypeRequest")
    public static class Request extends Base {}

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "NotificationTypeResponse")
    public static class Response extends Base {
        private Long id;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String createdBy;
        private String updatedBy;
    }
}
