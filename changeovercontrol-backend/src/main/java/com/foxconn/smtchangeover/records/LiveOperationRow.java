package com.foxconn.smtchangeover.records;

import com.foxconn.smtchangeover.enums.CheckListOperationStatus;

import java.time.LocalDateTime;

public record LiveOperationRow(
        Long operationId,
        String woSapNumber,
        String smtLine,
        String partNumber,
        CheckListOperationStatus status,
        LocalDateTime startTime
) {}
