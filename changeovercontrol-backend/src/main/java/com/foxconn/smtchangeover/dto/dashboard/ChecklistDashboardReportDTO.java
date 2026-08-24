package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.List;

@Value
@Builder
public class ChecklistDashboardReportDTO {
    String filterDescription;
    String issuedByRegistration;
    LocalDateTime issuedAt;

    ChecklistDashboardSummaryDTO summary;
    List<ChecklistDashboardRankingSectionDTO> rankingSections;
    List<ChecklistDashboardOperationRowDTO> operations;

    // Pre-formatted strings for PDF display
    String issuedAtFormatted;
    String periodLabel;
    String avgExecutionFormatted;

    // HTML bar charts generated on the backend, mirroring the two ECharts visualizations
    // from the dashboard (time mode and count mode) — see ChecklistDashboardPdfService.
    String timeChartHtml;
    String countChartHtml;
    int standardDurationMinutes;
}
