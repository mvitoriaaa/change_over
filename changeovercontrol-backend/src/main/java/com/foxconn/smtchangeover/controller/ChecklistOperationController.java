package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistOperationController;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationNextTabFilterTerms;
import com.foxconn.smtchangeover.service.ChecklistOperationService;
import com.foxconn.smtchangeover.service.UserService;
import com.foxconn.smtchangeover.service.pdf.ChecklistPdfServiceV1;
import com.foxconn.smtchangeover.service.pdf.ChecklistPdfServiceV2;
import com.foxconn.smtchangeover.service.pdf.PdfGenerationQueueService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/checklist-operation")
@RequiredArgsConstructor
@Slf4j
class ChecklistOperationController implements IChecklistOperationController {
    private final ChecklistOperationService checklistOpService;
    private final ChecklistPdfServiceV1 checklistPdfService;
    private final ChecklistPdfServiceV2 checklistPdfServiceV2;
    private final PdfGenerationQueueService pdfGenerationQueueService;
    private final UserService userService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping
    public ResponseEntity<Page<ChecklistOperationResponseDTO>> getAllChecklistOperations(
            @ParameterObject
            ChecklistOperationNextTabFilterTerms filtros,

            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @ParameterObject
            Pageable pageable
    ) {
        Page<ChecklistOperationResponseDTO> page = this.checklistOpService.getAllChecklistOperation(filtros, startDate, endDate, pageable);
        return ResponseEntity.ok(page);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/in-execution")
    public ResponseEntity<List<ChecklistOperationResponseDTO>> getLastChecklistOpFromLine() {
        List<ChecklistOperationResponseDTO> list = this.checklistOpService.getLastOperationsFromLines();
        return ResponseEntity.ok(list);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/history-tab")
    public ResponseEntity<Page<ChecklistOperationResponseDTO>> getAllChecklistOperationsForHistoryTab(
            @ParameterObject
            ChecklistOperationHistoryTabFilterTerms filtros,

            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @ParameterObject
            @PageableDefault(sort = "endTime", direction = Sort.Direction.DESC, page = 0, size = 10)
            Pageable pageable
    ) {
        Page<ChecklistOperationResponseDTO> page = this.checklistOpService
                .getAllChecklistOperationForHistoryTab(filtros, startDate, endDate, pageable);
        return ResponseEntity.ok(page);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/{id}")
    public ResponseEntity<ChecklistOperationWithItemsResponseDTO> getChecklistOperationById(
            @PathVariable("id") Long id) {

        ChecklistOperationWithItemsResponseDTO response =
                checklistOpService.getChecklistOperationById(id);

        System.out.println("ChecklistOperation Response: " + response);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @PostMapping("/start/{id}")
        public ResponseEntity<ChecklistOperationStartResponseDTO> startChecklistOperation(
            @PathVariable("id") Long workOrderId,
            @Valid @RequestBody ChecklistOperationStartRequestDTO request
    ) {
        ChecklistOperation operation = checklistOpService.startChecklistOperation(
            workOrderId,
            request.getChecklistId(),
            request.getFlowId(),
            request.getType()
        );

        ChecklistOperationStartResponseDTO successResponse = new ChecklistOperationStartResponseDTO(
                LocalDateTime.now(),
                HttpServletResponse.SC_OK,
            "Checklist started successfully.",
            operation.getId()
        );
        return ResponseEntity.ok(successResponse);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/get-part-numbers")
    public ResponseEntity<List<PartNumberDTO>> getAllPartNumbers() {
        List<PartNumberDTO> partNumbers = checklistOpService.getAvailablePartNumbers();
        return ResponseEntity.ok(partNumbers);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/get-smt-lines")
    public ResponseEntity<List<SmtLineDTO>> getAllSmtLines() {
        List<SmtLineDTO> smtLines = checklistOpService.getAvailableSmtLines();
        return ResponseEntity.ok(smtLines);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/{id}/report/v1")
    public ResponseEntity<byte[]> getChecklistReportV1(@PathVariable("id") Long id) {
        UserDTO.Response currentUser = this.userService.findSelfUser();
        String lang = currentUser.getDefaultLanguage();
        byte[] pdf = pdfGenerationQueueService.submit(() -> checklistPdfService.generateReport(id, lang, currentUser.getRegistrationNumber()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"checklist-report-v1-" + id + ".pdf\"")
                .body(pdf);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/{id}/report/v2")
    public ResponseEntity<byte[]> getChecklistReportV2(@PathVariable("id") Long id) {
        UserDTO.Response currentUser = this.userService.findSelfUser();
        String lang = currentUser.getDefaultLanguage();
        String registration = currentUser.getRegistrationNumber();
        byte[] pdf = pdfGenerationQueueService.submit(() -> checklistPdfServiceV2.generateReport(id, lang, registration));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"checklist-report-v2-" + id + ".pdf\"")
                .body(pdf);
    }
}