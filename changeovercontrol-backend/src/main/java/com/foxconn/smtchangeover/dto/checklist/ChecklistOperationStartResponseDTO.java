package com.foxconn.smtchangeover.dto.checklist;

import java.time.LocalDateTime;

public record ChecklistOperationStartResponseDTO(
        LocalDateTime timestamp,
        int status,
        String message,
        Long checklistOperationId
) {
}