package com.foxconn.smtchangeover.records;

import java.time.LocalDateTime;

public record DashboardOperationRow(
        Long id,
        String partNumber,
        String smtLine,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long delayTime,
        String status
) {}
