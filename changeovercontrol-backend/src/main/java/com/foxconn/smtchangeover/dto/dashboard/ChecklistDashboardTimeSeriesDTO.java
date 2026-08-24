package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ChecklistDashboardTimeSeriesDTO {
    String periodLabel;
    long operationCount;
    long avgMinutes;
    long lateCount;
}
