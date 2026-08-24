package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ChecklistDashboardSummaryDTO {
    long totalOperations;
    long avgExecutionMinutes;
    long onTimeCount;
    long lateCount;
    double onTimePct;
    double latePct;
}
