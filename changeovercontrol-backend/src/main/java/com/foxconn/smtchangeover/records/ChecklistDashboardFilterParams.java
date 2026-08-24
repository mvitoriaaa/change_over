package com.foxconn.smtchangeover.records;

import java.time.LocalDateTime;
import java.util.List;

public record ChecklistDashboardFilterParams(
        LocalDateTime startDate,
        LocalDateTime endDate,
        List<Long> departmentIds,
        List<String> smtLines,
        List<String> partNumbers,
        double standardDurationHours
) {}
