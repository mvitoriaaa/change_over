package com.foxconn.smtchangeover.service.pdf;

import com.foxconn.smtchangeover.dto.report.ChecklistOperationReportDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.ChecklistOperationResultAction;
import com.foxconn.smtchangeover.exceptions.ForbiddenOperationException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.records.PdfReportConfig;
import com.foxconn.smtchangeover.repository.ChecklistOccurrenceRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultOperatorRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChecklistPdfServiceV2 {

    private static final String TEMPLATE_PT = "reports/pt/checklist-report-v2";
    private static final String TEMPLATE_EN = "reports/en/checklist-report-v2";
    private static final long STANDARD_MINUTES = 240L;
    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final int TOP_N_CHART = 5;

    private final PdfGeneratorService pdfGeneratorService;
    private final ChecklistOperationRepository checklistOperationRepository;
    private final ChecklistOperationResultRepository resultRepository;
    private final ChecklistOccurrenceRepository occurrenceRepository;
    private final ChecklistOperationResultOperatorRepository operatorRepository;

    public byte[] generateReport(Long operationId, String lang, String userRegistration) throws IOException {
        boolean isPt = "pt-BR".equals(lang);

        ChecklistOperation operation = checklistOperationRepository.findById(operationId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist operation not found for ID: " + operationId));

        if (operation.getStatus() != CheckListOperationStatus.FINISHED) {
            throw new ForbiddenOperationException("Report is only available for completed operations");
        }

        List<ChecklistOperationResult> results = resultRepository.findByChecklistOperationIdWithDetails(operationId);

        Map<Long, List<ChecklistOccurrence>> occurrencesByResult =
                occurrenceRepository.findAllByChecklistOperationResultChecklistOperationId(operationId).stream()
                        .collect(Collectors.groupingBy(o -> o.getChecklistOperationResult().getId()));

        Map<Long, List<ChecklistOperationResultOperator>> operatorsByResult =
                operatorRepository.findAllByChecklistResultChecklistOperationId(operationId).stream()
                        .collect(Collectors.groupingBy(op -> op.getChecklistResult().getId()));

        ChecklistOperationReportDTO dto = buildReportDTO(
                operation, results, occurrencesByResult, operatorsByResult, isPt, userRegistration);

        PdfReportConfig config = isPt ? PdfReportConfig.checklistV2Default() : PdfReportConfig.checklistV2DefaultEn();
        return pdfGeneratorService.generate(isPt ? TEMPLATE_PT : TEMPLATE_EN, config, Map.of("report", dto));
    }

    private ChecklistOperationReportDTO buildReportDTO(
            ChecklistOperation operation,
            List<ChecklistOperationResult> results,
            Map<Long, List<ChecklistOccurrence>> occurrencesByResult,
            Map<Long, List<ChecklistOperationResultOperator>> operatorsByResult,
            boolean isPt,
            String issuedByRegistration) {

        long totalTimeMinutes  = operation.calculateDurationInMinutes();
        long totalDelayMinutes = Math.max(0L, totalTimeMinutes - STANDARD_MINUTES);

        boolean hasDelay    = totalTimeMinutes > STANDARD_MINUTES;
        long executed       = Math.min(totalTimeMinutes, STANDARD_MINUTES);
        long axisMax        = Math.max(totalTimeMinutes, STANDARD_MINUTES);
        String execBarW     = String.format("%.4f", axisMax > 0 ? executed * 100.0 / axisMax : 100.0);
        String execTickL    = String.format("%.4f", axisMax > 0 ? executed * 94.0  / axisMax :  94.0);
        boolean hasMiddle   = totalTimeMinutes > 0 && totalTimeMinutes != STANDARD_MINUTES;
        String execLabel    = formatHm(executed);
        String maxLabel     = hasDelay
                ? formatDelay(totalTimeMinutes - STANDARD_MINUTES)
                : formatHm(axisMax);

        List<ChecklistOperationReportDTO.ItemReport> items = results.stream()
                .map(r -> buildItemReport(r,
                        occurrencesByResult.getOrDefault(r.getId(), List.of()),
                        operatorsByResult.getOrDefault(r.getId(), List.of())))
                .collect(Collectors.toList());

        int totalItemsWithDelay = (int) items.stream().filter(i -> i.getDelayMinutes() > 0).count();
        double delayPercentage  = items.isEmpty() ? 0.0 : (totalItemsWithDelay * 100.0 / items.size());

        List<ChecklistOperationReportDTO.ItemReport> rankingByDelay = items.stream()
                .filter(i -> i.getDelayMinutes() > 0)
                .sorted(Comparator.comparingLong(ChecklistOperationReportDTO.ItemReport::getDelayMinutes).reversed())
                .collect(Collectors.toList());

        List<ChecklistOperationReportDTO.ItemReport> rankingByOccurrences = items.stream()
                .filter(i -> !i.getOccurrences().isEmpty())
                .sorted(Comparator.comparingInt((ChecklistOperationReportDTO.ItemReport i) ->
                        i.getOccurrences().size()).reversed())
                .collect(Collectors.toList());

        List<ChecklistOperationReportDTO.ItemReport> itemsWithOccurrences = items.stream()
                .filter(i -> !i.getOccurrences().isEmpty())
                .sorted(Comparator.comparing(i -> i.getPosition() != null ? i.getPosition() : Long.MAX_VALUE))
                .collect(Collectors.toList());

        List<ChecklistOperationReportDTO.ItemReport> delayTop5 = rankingByDelay.stream()
                .limit(TOP_N_CHART).collect(Collectors.toList());
        List<ChecklistOperationReportDTO.ItemReport> occTop5 = rankingByOccurrences.stream()
                .limit(TOP_N_CHART).collect(Collectors.toList());

        int delayAxisMax = computeAxisMax(
                delayTop5.stream().mapToLong(i -> (i.getDelayMinutes() + 59) / 60).max().orElse(0));
        int occAxisMax = computeAxisMax(
                occTop5.stream().mapToInt(i -> i.getOccurrences().size()).max().orElse(0));

        List<ChecklistOperationReportDTO.RankingBar> delayBars = buildDelayRankingBars(delayTop5, delayAxisMax);
        List<ChecklistOperationReportDTO.RankingBar> occBars   = buildOccurrenceRankingBars(occTop5, occAxisMax);

        Checklist checklist   = operation.getChecklist();
        String partNumber     = operation.getPartNumber() != null ? operation.getPartNumber() : "N/A";
        String smtLine        = operation.getSmtLine() != null ? operation.getSmtLine() : "N/A";
        String templateName   = checklist != null ? checklist.getTemplateName() : "N/A";
        WorkOrder workOrder   = operation.getWorkOrder();
        String workOrderSap   = (workOrder != null && workOrder.getWoSapNumber() != null) ? workOrder.getWoSapNumber() : "N/A";

        return ChecklistOperationReportDTO.builder()
                .partNumber(partNumber)
                .workOrderSap(workOrderSap)
                .smtLine(smtLine)
                .templateName(templateName)
                .startTime(operation.getStartTime())
                .endTime(operation.getEndTime())
                .totalTimeMinutes(totalTimeMinutes)
                .reportStatus(classifyStatus(totalDelayMinutes, isPt))
                .totalDelayMinutes(totalDelayMinutes)
                .issuedAt(LocalDateTime.now(MANAUS_ZONE))
                .issuedByRegistration(issuedByRegistration)
                .totalItems(items.size())
                .totalItemsWithDelay(totalItemsWithDelay)
                .delayPercentage(delayPercentage)
                .items(items)
                .rankingByDelay(rankingByDelay)
                .rankingByOccurrences(rankingByOccurrences)
                .itemsWithOccurrences(itemsWithOccurrences)
                .delayBars(delayBars)
                .delayAxisTicks(buildAxisTicks(delayAxisMax))
                .delayAxisTickPcts(buildAxisTickPcts(delayAxisMax))
                .occurrenceBars(occBars)
                .occurrenceAxisTicks(buildAxisTicks(occAxisMax))
                .occurrenceAxisTickPcts(buildAxisTickPcts(occAxisMax))
                .hasDelay(hasDelay)
                .hasMiddleTick(hasMiddle)
                .executedBarWidthCss(execBarW)
                .executedTickLeftCss(execTickL)
                .executedTimeLabel(execLabel)
                .maxTimeLabel(maxLabel)
                .build();
    }

    private ChecklistOperationReportDTO.ItemReport buildItemReport(
            ChecklistOperationResult result,
            List<ChecklistOccurrence> occurrences,
            List<ChecklistOperationResultOperator> operators) {

        ChecklistItens item = result.getChecklistItem();

        long expectedMinutes = 0L;
        if (item != null && item.getActivityTime() != null) {
            expectedMinutes = item.getActivityTime().getHour() * 60L + item.getActivityTime().getMinute();
        }

        long elapsedSeconds = 0L;
        if (result.getStartTime() != null && result.getEndTime() != null) {
            elapsedSeconds = ChronoUnit.SECONDS.between(result.getStartTime(), result.getEndTime());
        }

        long delaySeconds = Math.max(0L, elapsedSeconds - (expectedMinutes * 60));

        ChecklistOperationResultOperator playOp = operators.stream()
                .filter(op -> ChecklistOperationResultAction.PLAY.name().equals(op.getAction()))
                .min(Comparator.comparing(ChecklistOperationResultOperator::getTime,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        List<ChecklistOperationReportDTO.OccurrenceReport> occurrenceReports = occurrences.stream()
                .map(o -> ChecklistOperationReportDTO.OccurrenceReport.builder()
                        .occurrence(o.getOccurrence())
                        .solution(o.getSolution())
                        .iaSolution(o.getIaSolution())
                        .build())
                .collect(Collectors.toList());

        return ChecklistOperationReportDTO.ItemReport.builder()
                .position(item != null ? item.getPosition() : null)
                .description(item != null ? item.getDescription() : "N/A")
                .department(item != null && item.getDepartment() != null ? item.getDepartment().getName() : "N/A")
                .responsibleId(playOp != null ? playOp.getOperatorId() : null)
                .responsibleName(playOp != null ? playOp.getOperatorName() : null)
                .expectedMinutes(expectedMinutes)
                .elapsedMinutes(elapsedSeconds)
                .delayMinutes(delaySeconds)
                .elapsedFormatted(elapsedSeconds > 0 ? formatMs(elapsedSeconds) : "—")
                .delayFormatted(delaySeconds > 0 ? formatMs(delaySeconds) : "—")
                .occurrences(occurrenceReports)
                .build();
    }

    private static int computeAxisInterval(int maxValue) {
        if (maxValue <= 5)  return 1;
        if (maxValue <= 10) return 2;
        if (maxValue <= 20) return 5;
        if (maxValue <= 40) return 10;
        if (maxValue <= 80) return 20;
        return 50;
    }

    private static int computeAxisMax(long maxValue) {
        if (maxValue <= 0) return 10;
        int interval = computeAxisInterval((int) maxValue);
        long rem = maxValue % interval;
        return (int) (rem == 0 ? maxValue : maxValue + (interval - rem));
    }

    private static List<String> buildAxisTicks(int axisMax) {
        int interval = computeAxisInterval(axisMax);
        List<String> ticks = new ArrayList<>();
        for (int v = 0; v <= axisMax; v += interval) ticks.add(String.valueOf(v));
        return ticks;
    }

    private static List<String> buildAxisTickPcts(int axisMax) {
        int interval = computeAxisInterval(axisMax);
        List<String> pcts = new ArrayList<>();
        for (int v = 0; v <= axisMax; v += interval) {
            pcts.add(String.format("%.4f", axisMax > 0 ? v * 100.0 / axisMax : 0.0));
        }
        return pcts;
    }

    private static String formatMs(long totalSeconds) {
        long m = totalSeconds / 60;
        long s = totalSeconds % 60;
        return m + ":" + String.format("%02d", s);
    }

    private static List<ChecklistOperationReportDTO.RankingBar> buildDelayRankingBars(
            List<ChecklistOperationReportDTO.ItemReport> items, int axisMax) {
        return items.stream()
                .map(i -> ChecklistOperationReportDTO.RankingBar.builder()
                        .label(truncateLabel(i.getDescription()))
                        .widthPct(String.format("%.4f",
                                axisMax > 0 ? (i.getDelayMinutes() / 60.0) * 100.0 / axisMax : 0.0))
                        .build())
                .collect(Collectors.toList());
    }

    private static List<ChecklistOperationReportDTO.RankingBar> buildOccurrenceRankingBars(
            List<ChecklistOperationReportDTO.ItemReport> items, int axisMax) {
        return items.stream()
                .map(i -> ChecklistOperationReportDTO.RankingBar.builder()
                        .label(truncateLabel(i.getDescription()))
                        .widthPct(String.format("%.4f",
                                axisMax > 0 ? i.getOccurrences().size() * 100.0 / axisMax : 0.0))
                        .build())
                .collect(Collectors.toList());
    }

    private static String truncateLabel(String text) {
        if (text == null) return "";
        return text.length() <= 53 ? text : text.substring(0, 52) + "…";
    }

    private static String formatHm(long minutes) {
        long h = minutes / 60;
        long m = minutes % 60;
        return m == 0 ? h + "h" : h + "h" + String.format("%02d", m);
    }

    private static String formatDelay(long delayMinutes) {
        long h = delayMinutes / 60;
        long m = delayMinutes % 60;
        String base = "-" + h + "h" + (m > 0 ? String.format("%02d", m) : "");
        return m > 0 ? base + " min" : base;
    }

    private String classifyStatus(long totalDelayMinutes, boolean isPt) {
        if (totalDelayMinutes <= 0) return isPt ? "Concluído" : "Completed";
        return isPt ? "Concluído com Atraso" : "Completed with Delay";
    }
}
