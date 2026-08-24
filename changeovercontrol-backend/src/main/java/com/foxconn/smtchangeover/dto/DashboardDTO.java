package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

import java.util.List;

public class DashboardDTO {

    @Value
    @Builder
    @Schema(name = "DashboardChangeoverData")
    public static class ChangeoverData {
        Summary summary;
        List<AvgBySmtLine> avgBySmtLine;
        List<Bottleneck> bottlenecks;
        Compliance compliance;
        List<MonthlyTrend> monthlyTrend;
        List<AvgByPartNumber> avgByPartNumber;
        List<HistoryEntry> recentHistory;
    }

    @Value
    @Builder
    @Schema(name = "DashboardSummary")
    public static class Summary {
        long incomingCount;
        long inProgressCount;
        long completedCount;
        long avgCompletionMinutes;
    }

    @Value
    @Builder
    @Schema(name = "DashboardAvgBySmtLine")
    public static class AvgBySmtLine {
        String smtLine;
        long avgMinutes;
        long count;
    }

    @Value
    @Builder
    @Schema(name = "DashboardBottleneck")
    public static class Bottleneck {
        String itemDescription;
        long avgExecutionMinutes;
    }

    @Value
    @Builder
    @Schema(name = "DashboardCompliance")
    public static class Compliance {
        long onTimeCount;
        long lateCount;
        long avgDeviationMinutes;
    }

    @Value
    @Builder
    @Schema(name = "DashboardMonthlyTrend")
    public static class MonthlyTrend {
        int year;
        int month;
        long count;
        boolean isCurrentMonth;
    }

    @Value
    @Builder
    @Schema(name = "DashboardAvgByPartNumber")
    public static class AvgByPartNumber {
        String partNumber;
        long avgMinutes;
        long count;
    }

    @Value
    @Builder
    @Schema(name = "DashboardHistoryEntry")
    public static class HistoryEntry {
        Long operationId;
        String woNumber;
        String woSapNumber;
        String partNumber;
        String smtLine;
        String checklistName;
        Long checklistVersion;
        Long plannedMinutes;
        Long actualMinutes;
        Long delayMinutes;
        String statusLabel;
        String startTime;
        String endTime;
        String checklistStatus;
    }

    @Value
    @Builder
    @Schema(name = "DashboardFilterOptions")
    public static class FilterOptions {
        List<String> smtLines;
        List<String> partNumbers;
    }
}
