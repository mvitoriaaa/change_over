package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class ChecklistDashboardRankingSectionDTO {
    String title;
    String groupType;
    List<ChecklistDashboardRankingEntryDTO> entries;
    long maxRankingDelay;
}
