package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistOperationResultController;
import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.service.ChecklistOperationResultService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checklist-operation/result")
@RequiredArgsConstructor
@Slf4j
class ChecklistOperationResultController implements IChecklistOperationResultController {
    private final ChecklistOperationResultService checklistOpService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PatchMapping("/start/{id}")
    public ResponseEntity<ChecklistOperationResultResponseDTO> startChecklistOperation(
            @PathVariable("id") Long id
    ) {
        ChecklistOperationResultResponseDTO result = this.checklistOpService.startResult(id);
        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PatchMapping("/{id}")
    public ResponseEntity<ChecklistOperationResultResponseDTO> updateChecklistOperationResult(
            @PathVariable("id") Long id,
            @Valid @RequestBody ChecklistOperationResultRequestDTO result
    ) {
        ChecklistOperationResultResponseDTO resultUpdated = this.checklistOpService.updateResult(result, id);
        return ResponseEntity.ok(resultUpdated);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PostMapping("/{id}/report")
    public ResponseEntity<CheckListOperationResultReportResponseDTO> createChecklistOperationResultReport(
            @PathVariable("id") Long id,
            @Valid @RequestBody CheckListOperationResultReportRequestDTO report
    ) {
        CheckListOperationResultReportResponseDTO newReport = this.checklistOpService.createResultReport(report, id);
        return ResponseEntity.ok(newReport);
    }
}
