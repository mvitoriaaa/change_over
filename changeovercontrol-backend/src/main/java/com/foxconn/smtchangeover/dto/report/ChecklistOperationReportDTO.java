package com.foxconn.smtchangeover.dto.report;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ChecklistOperationReportDTO {

    private String partNumber;
    private String workOrderSap;
    private String smtLine;
    private String templateName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long totalTimeMinutes;
    private String reportStatus;
    private long totalDelayMinutes;
    private LocalDateTime issuedAt;
    private String issuedByRegistration;
    private int totalItems;
    private int totalItemsWithDelay;
    private double delayPercentage;
    private List<ItemReport> items;
    private List<ItemReport> rankingByDelay;
    private List<ItemReport> rankingByOccurrences;
    private String rankingByDelayChartDataUri;
    private String rankingByOccurrencesChartDataUri;
    private String gaugeSvg;
    private String timelineChartDataUri;
    private List<ItemReport> itemsWithOccurrences;

    // Ranking charts — HTML/CSS rendering
    private List<RankingBar> delayBars;
    private List<String> delayAxisTicks;
    private List<String> delayAxisTickPcts;
    private List<RankingBar> occurrenceBars;
    private List<String> occurrenceAxisTicks;
    private List<String> occurrenceAxisTickPcts;

    // Timeline chart fields (HTML/CSS rendering)
    private boolean hasDelay;
    private boolean hasMiddleTick;
    private String executedBarWidthCss;
    private String executedTickLeftCss;
    private String executedTimeLabel;
    private String maxTimeLabel;

    @Data
    @Builder
    public static class ItemReport {
        private Long position;
        private String description;
        private String department;
        private String responsibleId;
        private String responsibleName;
        private long expectedMinutes;
        private long elapsedMinutes;
        private long delayMinutes;
        private String elapsedFormatted;
        private String delayFormatted;
        private List<OccurrenceReport> occurrences;
    }

    @Data
    @Builder
    public static class OccurrenceReport {
        private String occurrence;
        private String solution;
        private String iaSolution;
    }

    @Data
    @Builder
    public static class RankingBar {
        private String label;
        private String widthPct;
    }
}
