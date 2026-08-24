package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.DashboardDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.repository.DashboardQueryRepository;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final int HISTORY_LIMIT = 5;
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final int BOTTLENECK_LIMIT = 10;
    private static final long STANDARD_DURATION_MINUTES = 240L;

    private final DashboardQueryRepository dashboardQueryRepository;
    private final WorkOrderRepository workOrderRepository;

    @Transactional(readOnly = true)
    public DashboardDTO.ChangeoverData getChangeoverData(String period, List<String> smtLines, List<String> partNumbers) {
        LocalDateTime since = resolveSince(period);
        List<String> filteredSmtLines = emptyToNull(smtLines);
        List<String> filteredPartNumbers = emptyToNull(partNumbers);

        List<ChecklistOperation> operations = dashboardQueryRepository.findOperations(since, filteredSmtLines, filteredPartNumbers);
        long incomingCount = dashboardQueryRepository.countWorkOrdersWithoutOperation(since, filteredSmtLines, filteredPartNumbers);

        return DashboardDTO.ChangeoverData.builder()
                .summary(buildSummary(operations, incomingCount))
                .avgBySmtLine(buildAvgBySmtLine(operations))
                .bottlenecks(buildBottlenecks(since, filteredSmtLines, filteredPartNumbers))
                .compliance(buildCompliance(operations))
                .monthlyTrend(buildMonthlyTrend(filteredSmtLines, filteredPartNumbers))
                .avgByPartNumber(buildAvgByPartNumber(operations))
                .recentHistory(buildRecentHistory(operations))
                .build();
    }

    @Transactional(readOnly = true)
    public DashboardDTO.FilterOptions getFilterOptions() {
        return DashboardDTO.FilterOptions.builder()
                .smtLines(workOrderRepository.findAllDistinctSmtLines())
                .partNumbers(workOrderRepository.findAllDistinctPartNumbers())
                .build();
    }

    // ── Summary ──────────────────────────────────────────────────────────────

    private DashboardDTO.Summary buildSummary(List<ChecklistOperation> ops, long incomingCount) {
        long inProgress = ops.stream().filter(o ->
                o.getStatus() == CheckListOperationStatus.IN_EXECUTION ||
                o.getStatus() == CheckListOperationStatus.LATE).count();
        long completed = ops.stream().filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED).count();

        OptionalDouble avg = ops.stream()
                .filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED
                        && o.getStartTime() != null && o.getEndTime() != null)
                .mapToLong(o -> Duration.between(o.getStartTime(), o.getEndTime()).toMinutes())
                .average();

        return DashboardDTO.Summary.builder()
                .incomingCount(incomingCount)
                .inProgressCount(inProgress)
                .completedCount(completed)
                .avgCompletionMinutes(avg.isPresent() ? (long) avg.getAsDouble() : 0L)
                .build();
    }

    // ── Avg by SMT Line ───────────────────────────────────────────────────────

    private List<DashboardDTO.AvgBySmtLine> buildAvgBySmtLine(List<ChecklistOperation> ops) {
        Map<String, List<Long>> durationsByLine = ops.stream()
                .filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED
                        && o.getSmtLine() != null
                        && o.getStartTime() != null && o.getEndTime() != null)
                .collect(Collectors.groupingBy(
                        ChecklistOperation::getSmtLine,
                        Collectors.mapping(
                                o -> Duration.between(o.getStartTime(), o.getEndTime()).toMinutes(),
                                Collectors.toList()
                        )
                ));

        return durationsByLine.entrySet().stream()
                .map(e -> DashboardDTO.AvgBySmtLine.builder()
                        .smtLine(e.getKey())
                        .avgMinutes((long) e.getValue().stream().mapToLong(Long::longValue).average().orElse(0))
                        .count(e.getValue().size())
                        .build())
                .sorted(Comparator.comparingLong(DashboardDTO.AvgBySmtLine::getAvgMinutes).reversed())
                .collect(Collectors.toList());
    }

    // ── Bottlenecks ───────────────────────────────────────────────────────────

    private List<DashboardDTO.Bottleneck> buildBottlenecks(LocalDateTime since, List<String> smtLines, List<String> partNumbers) {
        List<Object[]> rawData = dashboardQueryRepository.findBottleneckRawData(since, smtLines, partNumbers);

        Map<String, List<Long>> executionByItem = new LinkedHashMap<>();

        for (Object[] row : rawData) {
            String description = (String) row[0];
            LocalDateTime startTime = (LocalDateTime) row[1];
            LocalDateTime endTime = (LocalDateTime) row[2];

            if (description == null || startTime == null || endTime == null) continue;

            long actualMinutes = Duration.between(startTime, endTime).toMinutes();
            if (actualMinutes > 0) {
                executionByItem.computeIfAbsent(description, k -> new ArrayList<>()).add(actualMinutes);
            }
        }

        return executionByItem.entrySet().stream()
                .map(e -> DashboardDTO.Bottleneck.builder()
                        .itemDescription(e.getKey())
                        .avgExecutionMinutes((long) e.getValue().stream().mapToLong(Long::longValue).average().orElse(0))
                        .build())
                .sorted(Comparator.comparingLong(DashboardDTO.Bottleneck::getAvgExecutionMinutes).reversed())
                .limit(BOTTLENECK_LIMIT)
                .collect(Collectors.toList());
    }

    // ── Compliance ────────────────────────────────────────────────────────────

    private DashboardDTO.Compliance buildCompliance(List<ChecklistOperation> ops) {
        List<ChecklistOperation> finished = ops.stream()
                .filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED)
                .toList();

        long onTime = finished.stream().filter(o -> resolveDelay(o, actualMinutes(o)) <= 0).count();
        long late = finished.stream().filter(o -> resolveDelay(o, actualMinutes(o)) > 0).count();

        OptionalDouble avgDev = finished.stream()
                .mapToLong(o -> resolveDelay(o, actualMinutes(o)))
                .filter(d -> d > 0)
                .average();

        return DashboardDTO.Compliance.builder()
                .onTimeCount(onTime)
                .lateCount(late)
                .avgDeviationMinutes(avgDev.isPresent() ? (long) avgDev.getAsDouble() : 0L)
                .build();
    }

    // ── Monthly Trend — always last 6 months regardless of period filter ──────

    private List<DashboardDTO.MonthlyTrend> buildMonthlyTrend(List<String> smtLines, List<String> partNumbers) {
        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE);
        LocalDateTime trendSince = now.minusMonths(6);
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        List<Object[]> rows = dashboardQueryRepository.findMonthlyTrend(trendSince, smtLines, partNumbers);
        return rows.stream()
                .map(row -> {
                    int year = ((Number) row[0]).intValue();
                    int month = ((Number) row[1]).intValue();
                    return DashboardDTO.MonthlyTrend.builder()
                            .year(year)
                            .month(month)
                            .count(((Number) row[2]).longValue())
                            .isCurrentMonth(year == currentYear && month == currentMonth)
                            .build();
                })
                .collect(Collectors.toList());
    }

    // ── Avg by Part Number ────────────────────────────────────────────────────

    private List<DashboardDTO.AvgByPartNumber> buildAvgByPartNumber(List<ChecklistOperation> ops) {
        Map<String, List<Long>> durationsByPn = ops.stream()
                .filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED
                        && o.getPartNumber() != null
                        && o.getStartTime() != null && o.getEndTime() != null)
                .collect(Collectors.groupingBy(
                        ChecklistOperation::getPartNumber,
                        Collectors.mapping(
                                o -> Duration.between(o.getStartTime(), o.getEndTime()).toMinutes(),
                                Collectors.toList()
                        )
                ));

        return durationsByPn.entrySet().stream()
                .map(e -> DashboardDTO.AvgByPartNumber.builder()
                        .partNumber(e.getKey())
                        .avgMinutes((long) e.getValue().stream().mapToLong(Long::longValue).average().orElse(0))
                        .count(e.getValue().size())
                        .build())
                .sorted(Comparator.comparingLong(DashboardDTO.AvgByPartNumber::getAvgMinutes).reversed())
                .collect(Collectors.toList());
    }

    // ── Recent History ────────────────────────────────────────────────────────

    private List<DashboardDTO.HistoryEntry> buildRecentHistory(List<ChecklistOperation> ops) {
        return ops.stream()
                .filter(o -> o.getStatus() == CheckListOperationStatus.FINISHED && o.getEndTime() != null)
                .sorted(Comparator.comparing(ChecklistOperation::getEndTime).reversed())
                .limit(HISTORY_LIMIT)
                .map(this::toHistoryEntry)
                .collect(Collectors.toList());
    }

    private DashboardDTO.HistoryEntry toHistoryEntry(ChecklistOperation op) {
        Long plannedMinutes = null;
        String checklistName = null;
        Long checklistVersion = null;

        if (op.getChecklist() != null) {
            checklistName = op.getChecklist().getTemplateName();
            if (op.getChecklist().getTotalTime() != null) {
                LocalTime t = op.getChecklist().getTotalTime();
                plannedMinutes = (long) t.getHour() * 60 + t.getMinute();
            }
        }

        Long actualMinutes = null;
        if (op.getStartTime() != null && op.getEndTime() != null) {
            actualMinutes = Duration.between(op.getStartTime(), op.getEndTime()).toMinutes();
        }

        long delayMinutes = resolveDelay(op, actualMinutes);
        String woNumber = op.getWorkOrder() != null ? op.getWorkOrder().getWoNumber() : null;
        String woSapNumber = op.getWorkOrder() != null ? op.getWorkOrder().getWoSapNumber() : null;
        String statusLabel = delayMinutes > 0 ? "LATE" : "ON_TIME";

        String startTimeStr = op.getStartTime() != null ? op.getStartTime().format(ISO_FORMATTER) : null;
        String endTimeStr = op.getEndTime() != null ? op.getEndTime().format(ISO_FORMATTER) : null;
        String checklistStatus = delayMinutes > 0 ? "LATE" : "FINISHED";

        return DashboardDTO.HistoryEntry.builder()
                .operationId(op.getId())
                .woNumber(woNumber)
                .woSapNumber(woSapNumber)
                .partNumber(op.getPartNumber())
                .smtLine(op.getSmtLine())
                .checklistName(checklistName)
                .checklistVersion(checklistVersion)
                .plannedMinutes(plannedMinutes)
                .actualMinutes(actualMinutes)
                .delayMinutes(delayMinutes)
                .statusLabel(statusLabel)
                .startTime(startTimeStr)
                .endTime(endTimeStr)
                .checklistStatus(checklistStatus)
                .build();
    }

    private long resolveDelay(ChecklistOperation op, Long actualMinutes) {
        if (op.getDelayTime() != null) return op.getDelayTime();
        if (actualMinutes != null) return Math.max(0L, actualMinutes - STANDARD_DURATION_MINUTES);
        return 0L;
    }

    private Long actualMinutes(ChecklistOperation op) {
        if (op.getStartTime() == null || op.getEndTime() == null) return null;
        return Duration.between(op.getStartTime(), op.getEndTime()).toMinutes();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private LocalDateTime resolveSince(String period) {
        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE);
        return switch (period) {
            case "7d" -> now.minusDays(7);
            case "30d" -> now.minusDays(30);
            case "1y" -> now.minusYears(1);
            default -> now.minusMonths(6);
        };
    }

    private List<String> emptyToNull(List<String> list) {
        return (list == null || list.isEmpty()) ? null : list;
    }
}
