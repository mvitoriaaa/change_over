package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistDashboardController;
import com.foxconn.smtchangeover.dto.dashboard.*;
import com.foxconn.smtchangeover.records.ChecklistDashboardFilterParams;
import com.foxconn.smtchangeover.service.ChecklistDashboardService;
import com.foxconn.smtchangeover.service.UserService;
import com.foxconn.smtchangeover.service.pdf.ChecklistDashboardPdfService;
import com.foxconn.smtchangeover.service.pdf.PdfGenerationQueueService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@RequestMapping("/api/checklist-operation/dashboard")
@RequiredArgsConstructor
@Slf4j
class ChecklistDashboardController implements IChecklistDashboardController {

    private final ChecklistDashboardService dashboardService;
    private final ChecklistDashboardPdfService pdfService;
    private final PdfGenerationQueueService pdfGenerationQueueService;
    private final UserService userService;

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/summary")
    public ResponseEntity<ChecklistDashboardSummaryDTO> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(defaultValue = "4") double standardDurationHours) {

        var params = new ChecklistDashboardFilterParams(startDate, endDate, departmentIds, smtLines, partNumbers,
                standardDurationHours > 0 ? standardDurationHours : 4);
        return ResponseEntity.ok(dashboardService.getSummary(params));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/time-series")
    public ResponseEntity<List<ChecklistDashboardTimeSeriesDTO>> getTimeSeries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(defaultValue = "DAY") String groupBy,
            @RequestParam(defaultValue = "4") double standardDurationHours) {

        var params = new ChecklistDashboardFilterParams(startDate, endDate, departmentIds, smtLines, partNumbers,
                standardDurationHours > 0 ? standardDurationHours : 4);
        return ResponseEntity.ok(dashboardService.getTimeSeries(params, groupBy));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/ranking")
    public ResponseEntity<List<ChecklistDashboardRankingSectionDTO>> getRanking(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(defaultValue = "MOST_DELAYED") String sortBy,
            @RequestParam(required = false) List<String> rankBy,
            @RequestParam(defaultValue = "4") double standardDurationHours) {

        var params = new ChecklistDashboardFilterParams(startDate, endDate, departmentIds, smtLines, partNumbers,
                standardDurationHours > 0 ? standardDurationHours : 4);
        return ResponseEntity.ok(dashboardService.getRankingSections(params, sortBy, rankBy));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/operations")
    public ResponseEntity<Page<ChecklistDashboardOperationRowDTO>> getOperations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(defaultValue = "MOST_RECENT") String sortBy,
            @RequestParam(defaultValue = "4") double standardDurationHours,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {

        var params = new ChecklistDashboardFilterParams(startDate, endDate, departmentIds, smtLines, partNumbers,
                standardDurationHours > 0 ? standardDurationHours : 4);
        return ResponseEntity.ok(dashboardService.getOperations(params, sortBy, pageable));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/filter-options")
    public ResponseEntity<ChecklistDashboardFilterOptionsDTO> getFilterOptions() {
        return ResponseEntity.ok(dashboardService.getFilterOptions());
    }

    @PreAuthorize("hasAnyAuthority('ADMIN','COORDINATOR_CHECKLIST_OPERATOR','MANAGER_CHECKLIST_OPERATOR'," +
                  "'COORDINATOR_CHECKLIST_MANAGEMENT','MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/report/pdf")
    public void downloadPdf(
            @RequestBody ChecklistDashboardPdfRequestDTO req,
            HttpServletResponse response) {

        var params = new ChecklistDashboardFilterParams(
                req.getStartDate(), req.getEndDate(), req.getDepartmentIds(),
                req.getSmtLines(), req.getPartNumbers(),
                req.getStandardDurationHours() > 0 ? req.getStandardDurationHours() : 4
        );
        var currentUser = userService.findSelfUser();
        String lang = currentUser.getDefaultLanguage();
        String registration = currentUser.getRegistrationNumber();
        String sortBy = req.getSortBy() != null ? req.getSortBy() : "MOST_DELAYED";
        List<String> rankBy = req.getRankBy();
        String chartMode = "count".equals(req.getChartMode()) ? "count" : "time";

        try {
            byte[] pdf = pdfGenerationQueueService.submit(
                    () -> pdfService.generateReport(params, sortBy, rankBy, lang, registration, chartMode)
            );
            response.setContentType(MediaType.APPLICATION_PDF_VALUE);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"checklist-dashboard.pdf\"");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
        } catch (Exception e) {
            log.error("Error generating checklist dashboard PDF", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
