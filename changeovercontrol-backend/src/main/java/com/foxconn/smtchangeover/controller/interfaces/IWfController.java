package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.wf.WfRequestDTO;
import com.foxconn.smtchangeover.dto.wf.WfResponseDTO;
import com.foxconn.smtchangeover.dto.wfView.WfViewResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "Work Orders vs FeederList")
public interface IWfController {
    // POST /api/work-orders

    @Operation(summary = "Gerar um Wf", description = "Dados enviados pelo cross checking")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "WF criada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @PostMapping
    ResponseEntity<WfResponseDTO> createWf(@Valid @RequestBody WfRequestDTO workOrder);

    @Tag(name = "Work Orders vs FeederList")
    @Operation(summary = "Retorna listagem de WFs", description = "Retorna wfs seguindo hierarquia de exibição")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "WF encontrada"),
            @ApiResponse(responseCode = "404", description = "WF não encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping
    ResponseEntity<Page<WfViewResponseDTO>> getAllWfs(
            @Parameter(hidden = true)
            @RequestParam MultiValueMap<String, String> filtros,

            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @org.springdoc.core.annotations.ParameterObject Pageable pageable
    );


    @Tag(name = "Work Orders vs FeederList")
    @Operation(summary = "Historico de atividades",
            description = "Retorna histórico de atividades realizadas em cima do determinado partNumber. " +
                    "Opcionalmente pode filtrar por uma Work Order específica usando o parâmetro woSapNumber")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Histórico encontrado"),
            @ApiResponse(responseCode = "404", description = "WF não encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping
    ResponseEntity<Page<HistoryDTO>> getWfHistoryById(
            @Parameter(description = "Número da peça (Part Number)", required = true, example = "PART123")
            @PathVariable String partNumber,

            @Parameter(description = "Número SAP da Work Order (opcional). Se fornecido, filtra o histórico para esta WO específica",
                    required = false, example = "WO456789")
            @RequestParam(required = false) String woSapNumber,

            @PageableDefault Pageable pageable
    );


    @Tag(name = "Work Orders vs FeederList")
    @Operation(summary = "PartNumber WF", description = "Retorna partNumbers presentes na listagem de WF para inclui-los ao filtro")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "WF encontrada"),
            @ApiResponse(responseCode = "404", description = "WF não encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping
    ResponseEntity<List<PartNumberDTO>> getAllPartNumbers();

}