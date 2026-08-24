package com.foxconn.smtchangeover.records;

import java.time.LocalDateTime;

public record DashboardOperationBasicRow(
        Long operationId,
        int year, int month, int day,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String smtLine,
        String partNumber,
        String woSapNumber
) {}
