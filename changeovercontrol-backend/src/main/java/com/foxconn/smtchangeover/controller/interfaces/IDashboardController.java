package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.DashboardDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_DASHBOARD, description = "Dashboard de Changeover SMT")
@RequestMapping("/api/dashboard/changeover")
public interface IDashboardController {

    @Operation(summary = "Dados completos do dashboard changeover (resumo, gráficos, histórico)")
    @GetMapping
    ResponseEntity<DashboardDTO.ChangeoverData> getChangeoverData(
            @RequestParam(defaultValue = "6m") String period,
            @RequestParam(name = "smtLine", required = false) List<String> smtLines,
            @RequestParam(name = "partNumber", required = false) List<String> partNumbers
    );

    @Operation(summary = "Opções de filtro disponíveis (linhas SMT e part numbers existentes)")
    @GetMapping("/filter-options")
    ResponseEntity<DashboardDTO.FilterOptions> getFilterOptions();
}
