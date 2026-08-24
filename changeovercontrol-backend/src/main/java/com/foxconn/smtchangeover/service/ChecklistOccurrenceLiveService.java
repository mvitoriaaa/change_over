package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveFilterOptionsDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSectionDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSummaryDTO;
import com.foxconn.smtchangeover.mapper.ChecklistOccurrenceMapper;
import com.foxconn.smtchangeover.model.ChecklistOccurrence;
import com.foxconn.smtchangeover.records.ChecklistOccurrenceLiveFilterParams;
import com.foxconn.smtchangeover.records.LiveOperationRow;
import com.foxconn.smtchangeover.repository.ChecklistOccurrenceLiveQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChecklistOccurrenceLiveService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final ChecklistOccurrenceLiveQueryRepository queryRepository;
    private final ChecklistOccurrenceMapper mapper;

    public ChecklistOccurrenceLiveSummaryDTO getSummary(ChecklistOccurrenceLiveFilterParams params) {
        List<LiveOperationRow> operations = queryRepository.fetchActiveOperations(params);
        if (operations.isEmpty()) {
            return ChecklistOccurrenceLiveSummaryDTO.builder()
                    .totalOccurrences(0).totalExecutionMinutes(0)
                    .pctItemsPending(0.0).pctItemsWithOccurrence(0.0)
                    .build();
        }

        List<Long> operationIds = operations.stream().map(LiveOperationRow::operationId).toList();
        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE);

        long totalOccurrences = queryRepository.fetchOccurrencesForOperations(operationIds, params.technique()).size();

        long totalExecutionMinutes = operations.stream()
                .mapToLong(o -> o.startTime() != null ? Duration.between(o.startTime(), now).toMinutes() : 0L)
                .sum();

        Map<Long, long[]> itemTotals = queryRepository.fetchItemTotalsAndPending(operationIds);
        Map<Long, Long> itemsWithOccurrence = queryRepository.fetchItemsWithOccurrenceCount(operationIds);

        long totalItems = itemTotals.values().stream().mapToLong(v -> v[0]).sum();
        long pendingItems = itemTotals.values().stream().mapToLong(v -> v[1]).sum();
        long itemsWithOccurrenceCount = itemsWithOccurrence.values().stream().mapToLong(Long::longValue).sum();

        double pctItemsPending = totalItems > 0 ? pendingItems * 100.0 / totalItems : 0.0;
        double pctItemsWithOccurrence = totalItems > 0 ? itemsWithOccurrenceCount * 100.0 / totalItems : 0.0;

        return ChecklistOccurrenceLiveSummaryDTO.builder()
                .totalOccurrences(totalOccurrences)
                .totalExecutionMinutes(totalExecutionMinutes)
                .pctItemsPending(Math.round(pctItemsPending * 10.0) / 10.0)
                .pctItemsWithOccurrence(Math.round(pctItemsWithOccurrence * 10.0) / 10.0)
                .build();
    }

    public List<ChecklistOccurrenceLiveSectionDTO> getSections(ChecklistOccurrenceLiveFilterParams params, String groupBy) {
        List<LiveOperationRow> operations = queryRepository.fetchActiveOperations(params);
        if (operations.isEmpty()) return List.of();

        List<Long> operationIds = operations.stream().map(LiveOperationRow::operationId).toList();
        List<ChecklistOccurrenceResponseDTO> occurrences = queryRepository.fetchOccurrencesForOperations(operationIds, params.technique())
                .stream().map(mapper::toResponse).toList();

        if (params.hasAnyFilter()) {
            return buildGroupedSections(occurrences, groupBy);
        }
        return buildOperationSections(operations, occurrences);
    }

    private List<ChecklistOccurrenceLiveSectionDTO> buildOperationSections(List<LiveOperationRow> operations,
                                                                            List<ChecklistOccurrenceResponseDTO> occurrences) {
        Map<Long, List<ChecklistOccurrenceResponseDTO>> byOperation = occurrences.stream()
                .collect(Collectors.groupingBy(ChecklistOccurrenceResponseDTO::getChecklistOperationId, LinkedHashMap::new, Collectors.toList()));

        List<ChecklistOccurrenceLiveSectionDTO> sections = new ArrayList<>();
        for (LiveOperationRow op : operations) {
            sections.add(ChecklistOccurrenceLiveSectionDTO.builder()
                    .sectionType("OPERATION")
                    .sectionKey(null)
                    .checklistOperationId(op.operationId())
                    .woSapNumber(op.woSapNumber())
                    .smtLine(op.smtLine())
                    .partNumber(op.partNumber())
                    .status(op.status())
                    .occurrences(byOperation.getOrDefault(op.operationId(), List.of()))
                    .build());
        }
        return sections;
    }

    private List<ChecklistOccurrenceLiveSectionDTO> buildGroupedSections(List<ChecklistOccurrenceResponseDTO> occurrences,
                                                                          String groupBy) {
        boolean byPost = "POST".equalsIgnoreCase(groupBy);
        String sectionType = byPost ? "POST" : "DEPARTMENT";

        Map<String, List<ChecklistOccurrenceResponseDTO>> grouped = occurrences.stream()
                .collect(Collectors.groupingBy(
                        o -> {
                            String key = byPost ? o.getPostName() : o.getDepartmentName();
                            return key != null ? key : "N/A";
                        },
                        LinkedHashMap::new,
                        Collectors.toList()));

        return grouped.entrySet().stream()
                .map(e -> ChecklistOccurrenceLiveSectionDTO.builder()
                        .sectionType(sectionType)
                        .sectionKey(e.getKey())
                        .checklistOperationId(null)
                        .woSapNumber(null)
                        .smtLine(null)
                        .partNumber(null)
                        .status(null)
                        .occurrences(e.getValue())
                        .build())
                .sorted(Comparator.comparing(ChecklistOccurrenceLiveSectionDTO::getSectionKey))
                .toList();
    }

    public ChecklistOccurrenceLiveFilterOptionsDTO getFilterOptions() {
        return ChecklistOccurrenceLiveFilterOptionsDTO.builder()
                .woSapNumbers(queryRepository.fetchDistinctWoSapNumbers())
                .smtLines(queryRepository.fetchDistinctSmtLines())
                .partNumbers(queryRepository.fetchDistinctPartNumbers())
                .build();
    }
}
