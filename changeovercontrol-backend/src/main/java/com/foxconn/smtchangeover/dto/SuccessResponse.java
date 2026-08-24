package com.foxconn.smtchangeover.dto;

import java.time.LocalDateTime;

public record SuccessResponse(
        LocalDateTime timestamp,
        int status,
        String message) {
}