package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveFilterOptionsDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSectionDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSummaryDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_CHECKLIST_OCCURRENCE_LIVE)
public interface IChecklistOccurrenceLiveController {

    @Operation(summary = "Resumo (knobs) das ocorrências das execuções de checklist atualmente ativas")
    @GetMapping("/summary")
    ResponseEntity<ChecklistOccurrenceLiveSummaryDTO> getSummary(
            @RequestParam(required = false) List<String> woSapNumbers,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @Parameter(description = "true = apenas técnicas, false = apenas não técnicas, omitido = ambas")
            @RequestParam(required = false) Boolean technique
    );

    @Operation(summary = "Seções de ocorrências: por operação em execução (sem filtro) ou por posto/departamento (com filtro)")
    @GetMapping("/sections")
    ResponseEntity<List<ChecklistOccurrenceLiveSectionDTO>> getSections(
            @RequestParam(required = false) List<String> woSapNumbers,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @Parameter(description = "true = apenas técnicas, false = apenas não técnicas, omitido = ambas")
            @RequestParam(required = false) Boolean technique,
            @Parameter(description = "POST ou DEPARTMENT (padrão: DEPARTMENT) — usado apenas quando há algum filtro aplicado")
            @RequestParam(defaultValue = "DEPARTMENT") String groupBy
    );

    @Operation(summary = "Opções de filtro (W.O SAP, linhas e part numbers) restritas às execuções ativas")
    @GetMapping("/filter-options")
    ResponseEntity<ChecklistOccurrenceLiveFilterOptionsDTO> getFilterOptions();
}
