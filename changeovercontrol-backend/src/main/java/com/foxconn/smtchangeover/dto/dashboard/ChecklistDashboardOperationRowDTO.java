package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class ChecklistDashboardOperationRowDTO {
    Long operationId;
    String partNumber;
    String smtLine;
    String department;
    String operatorRegistration;
    String operatorName;
    LocalDateTime startTime;
    LocalDateTime endTime;
    long totalMinutes;
    long delayMinutes;
    String status;
}
