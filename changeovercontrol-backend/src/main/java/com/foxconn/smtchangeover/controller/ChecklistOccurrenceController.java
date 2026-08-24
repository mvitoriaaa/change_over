package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistOccurrenceController;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceRequestDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.service.ChecklistOccurrenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checklist-occurrence")
@RequiredArgsConstructor
@Slf4j
public class ChecklistOccurrenceController implements IChecklistOccurrenceController {

    private final ChecklistOccurrenceService checklistOccurrenceService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PostMapping
    public ResponseEntity<ChecklistOccurrenceResponseDTO> create(@Valid @RequestBody ChecklistOccurrenceRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checklistOccurrenceService.create(dto));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/{id}")
    public ResponseEntity<ChecklistOccurrenceResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(checklistOccurrenceService.getById(id));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PutMapping("/{id}")
    public ResponseEntity<ChecklistOccurrenceResponseDTO> update(@PathVariable Long id,
                                                                 @Valid @RequestBody ChecklistOccurrenceRequestDTO dto) {
        return ResponseEntity.ok(checklistOccurrenceService.update(id, dto));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        checklistOccurrenceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/checklist-operation-result/{checklistOperationResultId}")
    public ResponseEntity<Page<ChecklistOccurrenceResponseDTO>> getAllByChecklistOperationResultId(
            @PathVariable Long checklistOperationResultId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(checklistOccurrenceService.getAllByChecklistOperationResultId(checklistOperationResultId, pageable));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/count/checklist-operation/{checklistOperationId}")
    public ResponseEntity<Long> countByChecklistOperationId(@PathVariable Long checklistOperationId) {
        return ResponseEntity.ok(checklistOccurrenceService.countByChecklistOperationId(checklistOperationId));
    }
}