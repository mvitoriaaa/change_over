package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ChecklistDashboardRankingEntryDTO {
    String groupKey;
    String groupType;
    long operationCount;
    long avgExecutionMinutes;
    long avgDelayMinutes;
    double complianceRate;
}
