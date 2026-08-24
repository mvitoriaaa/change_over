package com.foxconn.smtchangeover.dto.checklistOccurrenceLive;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ChecklistOccurrenceLiveSummaryDTO {
    long totalOccurrences;
    long totalExecutionMinutes;
    double pctItemsPending;
    double pctItemsWithOccurrence;
}
