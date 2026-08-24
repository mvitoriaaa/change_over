package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.dashboard.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = SwaggerConfig.TAG_CHECKLIST_DASHBOARD)
public interface IChecklistDashboardController {

    @Operation(summary = "Resumo de métricas para os cards do dashboard")
    @GetMapping("/summary")
    ResponseEntity<ChecklistDashboardSummaryDTO> getSummary(
            @Parameter(description = "Data de início (ISO 8601)") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @Parameter(description = "Data de fim (ISO 8601)") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @Parameter(description = "Duração padrão em horas para cálculo de atraso (padrão: 4)")
            @RequestParam(defaultValue = "4") double standardDurationHours
    );

    @Operation(summary = "Série temporal de operações por período (DAY, WEEK, MONTH ou DEPARTMENT)")
    @GetMapping("/time-series")
    ResponseEntity<List<ChecklistDashboardTimeSeriesDTO>> getTimeSeries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @Parameter(description = "DAY, WEEK, MONTH ou DEPARTMENT") @RequestParam(defaultValue = "DAY") String groupBy,
            @RequestParam(defaultValue = "4") double standardDurationHours
    );

    @Operation(summary = "Ranking por uma ou mais dimensões (SMT_LINE, PART_NUMBER)")
    @GetMapping("/ranking")
    ResponseEntity<List<ChecklistDashboardRankingSectionDTO>> getRanking(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @Parameter(description = "MOST_DELAYED | FASTEST | MOST_OPERATIONS | COMPLIANCE_RATE")
            @RequestParam(defaultValue = "MOST_DELAYED") String sortBy,
            @Parameter(description = "SMT_LINE | PART_NUMBER — múltiplos valores permitidos")
            @RequestParam(required = false) List<String> rankBy,
            @RequestParam(defaultValue = "4") double standardDurationHours
    );

    @Operation(summary = "Listagem paginada de operações individuais")
    @GetMapping("/operations")
    ResponseEntity<Page<ChecklistDashboardOperationRowDTO>> getOperations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> departmentIds,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(defaultValue = "MOST_RECENT") String sortBy,
            @RequestParam(defaultValue = "4") double standardDurationHours,
            Pageable pageable
    );

    @Operation(summary = "Opções de filtro (departamentos, linhas, part numbers)")
    @GetMapping("/filter-options")
    ResponseEntity<ChecklistDashboardFilterOptionsDTO> getFilterOptions();

    @Operation(summary = "Gera relatório PDF com gráfico embutido (POST)")
    @PostMapping("/report/pdf")
    void downloadPdf(
            @RequestBody ChecklistDashboardPdfRequestDTO req,
            HttpServletResponse response
    );
}
