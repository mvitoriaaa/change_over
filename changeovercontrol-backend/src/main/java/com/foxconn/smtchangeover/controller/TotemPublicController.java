package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveFilterOptionsDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSectionDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.records.ChecklistOccurrenceLiveFilterParams;
import com.foxconn.smtchangeover.service.ChecklistOccurrenceLiveService;
import com.foxconn.smtchangeover.service.ChecklistOccurrenceService;
import com.foxconn.smtchangeover.service.ChecklistOperationService;
import com.foxconn.smtchangeover.service.WorkOrderService;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/totem")
@RequiredArgsConstructor
public class TotemPublicController {

    private final WorkOrderService workOrderService;
    private final ChecklistOperationService checklistOperationService;
    private final ChecklistOccurrenceService checklistOccurrenceService;
    private final ChecklistOccurrenceLiveService checklistOccurrenceLiveService;

    @GetMapping("/work-orders/current-view-tab")
    public ResponseEntity<Page<WorkOrderResponseDTO>> getCurrentViewTab(
            @RequestParam MultiValueMap<String, String> filtros,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        if (keyword != null && !keyword.isEmpty()) {
            filtros.set("keyword", keyword);
        }
        Page<WorkOrder> workOrders = workOrderService.getAllWorkOrdersForCurrentViewTab(filtros, startDate, endDate, pageable);
        return ResponseEntity.ok(workOrders.map(WorkOrderResponseDTO::fromEntity));
    }

    @GetMapping("/work-orders/part-numbers")
    public ResponseEntity<List<PartNumberDTO>> getPartNumbers() {
        return ResponseEntity.ok(workOrderService.getAvailablePartNumbers());
    }

    @GetMapping("/work-orders/smt-lines")
    public ResponseEntity<List<SmtLineDTO>> getSmtLines() {
        return ResponseEntity.ok(workOrderService.getAvailableSmtLines());
    }

    @GetMapping("/checklist-operation/in-execution")
    public ResponseEntity<List<ChecklistOperationResponseDTO>> getInExecution() {
        return ResponseEntity.ok(checklistOperationService.getLastOperationsFromLines());
    }

    @GetMapping("/checklist-operation/{id}")
    public ResponseEntity<ChecklistOperationWithItemsResponseDTO> getChecklistOperationById(@PathVariable Long id) {
        return ResponseEntity.ok(checklistOperationService.getChecklistOperationById(id));
    }

    @GetMapping("/checklist-occurrence/count/{checklistOperationId}")
    public ResponseEntity<Long> countOccurrences(@PathVariable Long checklistOperationId) {
        return ResponseEntity.ok(checklistOccurrenceService.countByChecklistOperationId(checklistOperationId));
    }

    @GetMapping("/checklist-occurrence/result/{resultId}")
    public ResponseEntity<Page<ChecklistOccurrenceResponseDTO>> getOccurrencesByResult(
            @PathVariable Long resultId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(checklistOccurrenceService.getAllByChecklistOperationResultId(resultId, pageable));
    }

    @GetMapping("/checklist-occurrence/operation/{operationId}")
    public ResponseEntity<List<ChecklistOccurrenceResponseDTO>> getOccurrencesByOperation(@PathVariable Long operationId) {
        return ResponseEntity.ok(checklistOccurrenceService.getAllByChecklistOperationId(operationId));
    }

    @GetMapping("/checklist-occurrence/live/sections")
    public ResponseEntity<List<ChecklistOccurrenceLiveSectionDTO>> getLiveSections(
            @RequestParam(required = false) List<String> woSapNumbers,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(required = false) Boolean technique,
            @RequestParam(defaultValue = "DEPARTMENT") String groupBy) {
        var params = new ChecklistOccurrenceLiveFilterParams(woSapNumbers, smtLines, partNumbers, technique);
        return ResponseEntity.ok(checklistOccurrenceLiveService.getSections(params, groupBy));
    }

    @GetMapping("/checklist-occurrence/live/filter-options")
    public ResponseEntity<ChecklistOccurrenceLiveFilterOptionsDTO> getLiveFilterOptions() {
        return ResponseEntity.ok(checklistOccurrenceLiveService.getFilterOptions());
    }
}

