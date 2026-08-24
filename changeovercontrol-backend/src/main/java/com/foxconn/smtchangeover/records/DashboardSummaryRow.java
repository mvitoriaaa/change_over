package com.foxconn.smtchangeover.records;

import java.time.LocalDateTime;

public record DashboardSummaryRow(LocalDateTime startTime, LocalDateTime endTime, Long delayTime) {}
