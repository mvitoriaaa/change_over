package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationNextTabFilterTerms;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = SwaggerConfig.TAG_CHECK_LIST_OPERATION)
public interface IChecklistOperationController {

    @Operation(
            summary = "Buscar todas as operações de checklist por status e paginação",
            description = "Retorna lista paginada de operações de checklist filtrada por status"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de operações de checklist recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = ChecklistOperationResponseDTO.class))),
            @ApiResponse(responseCode = "204", description = "Nenhuma operação de checklist encontrada para os critérios informados")
    })
    @GetMapping
    ResponseEntity<Page<ChecklistOperationResponseDTO>> getAllChecklistOperations(
            @ParameterObject
            ChecklistOperationNextTabFilterTerms filtros,

            @Parameter(
                    description = "Data de início para filtrar por período (formato ISO 8601)",
                    example = "2023-12-01T00:00:00"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @Parameter(
                    description = "Data de fim para filtrar por período (formato ISO 8601)",
                    example = "2023-12-31T23:59:59"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @ParameterObject
            Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Buscar última operação de checklist de cada linha",
            description = "Retorna a última operação de checklist de cada linha SMT. " +
                    "Para cada linha, retorna a operação mais recente com status IN_EXECUTION, " +
                    "ou caso não exista, retorna a última operação com status FINISHED."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de últimas operações recuperada com sucesso",
                    content = @Content(
                            schema = @Schema(
                                    implementation = ChecklistOperationResponseDTO.class,
                                    type = "array"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "204",
                    description = "Nenhuma operação de checklist encontrada"
            )
    })
    @GetMapping("/in-execution")
    ResponseEntity<List<ChecklistOperationResponseDTO>> getLastChecklistOpFromLine();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Buscar todas as operações de checklist para o status de finalizado e paginação",
            description = "Retorna lista paginada de operações de checklist filtrada por status de finalizado"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de operações de checklist recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = ChecklistOperationResponseDTO.class))),
            @ApiResponse(responseCode = "204", description = "Nenhuma operação de checklist encontrada para os critérios informados")
    })
    @GetMapping("/history-tab")
    ResponseEntity<Page<ChecklistOperationResponseDTO>> getAllChecklistOperationsForHistoryTab(
            @ParameterObject
            ChecklistOperationHistoryTabFilterTerms filtros,

            @Parameter(
                    description = "Data de início para filtrar por período (formato ISO 8601)",
                    example = "2023-12-01T00:00:00"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @Parameter(
                    description = "Data de fim para filtrar por período (formato ISO 8601)",
                    example = "2023-12-31T23:59:59"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @ParameterObject
            Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Buscar operação de checklist por ID",
            description = "Retorna uma operação de checklist específica"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Operação de checklist encontrada",
                    content = @Content(schema = @Schema(implementation = ChecklistOperationResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Operação de checklist não encontrada")
    })
    @GetMapping("/{id}")
    ResponseEntity<ChecklistOperationWithItemsResponseDTO> getChecklistOperationById(@PathVariable Long id);

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Iniciar execução do checklist",
            description = "Muda o status da checklist para IN_EXECUTION, guarda o horário de início e cria os registros para guardar as respostas"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Checklist inicada com sucesso",
                    content = @Content(
                            schema = @Schema(implementation = ChecklistOperationStartResponseDTO.class)
                    )
            )
    })
    @PostMapping("/start/{id}")
    ResponseEntity<ChecklistOperationStartResponseDTO> startChecklistOperation(
            @Parameter(
                    description = "ID da Work Order",
                    required = true
            )
            @PathVariable Long id,

            @Valid @RequestBody ChecklistOperationStartRequestDTO request
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(summary = "Busca os part numbers pertencentes ao Checklist")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca foi realizada com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = PartNumberDTO.class)
                    )
            )
    })
    @GetMapping("get-part-numbers")
    ResponseEntity<List<PartNumberDTO>> getAllPartNumbers();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Busca uma lista de linha SMT",
            description = "Realiza uma busca de linhas SMT cadastradas para popular o filtro"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada"
            )
    })
    @GetMapping("get-smt-lines")
    ResponseEntity<List<SmtLineDTO>> getAllSmtLines();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Gera relatório PDF V1 da operação de checklist",
            description = "Gera e retorna o relatório PDF na versão 1 da operação de checklist finalizada. " +
                    "Retorna HTTP 503 se o servidor estiver ocupado gerando outros relatórios."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "PDF V1 gerado com sucesso",
                    content = @Content(mediaType = "application/pdf")
            ),
            @ApiResponse(responseCode = "403", description = "Operação ainda não concluída"),
            @ApiResponse(responseCode = "404", description = "Operação não encontrada"),
            @ApiResponse(responseCode = "503", description = "Servidor ocupado, tente novamente em instantes")
    })
    @GetMapping("/{id}/report/v1")
    ResponseEntity<byte[]> getChecklistReportV1(
            @Parameter(
                    description = "ID da ChecklistOperation",
                    required = true
            )
            @PathVariable Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Gera relatório PDF V2 da operação de checklist",
            description = "Gera e retorna o relatório PDF na versão 2 da operação de checklist finalizada. " +
                    "A V2 possui layout e conteúdo aprimorados em relação à V1. " +
                    "Retorna HTTP 503 se o servidor estiver ocupado gerando outros relatórios."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "PDF V2 gerado com sucesso",
                    content = @Content(mediaType = "application/pdf")
            ),
            @ApiResponse(responseCode = "403", description = "Operação ainda não concluída"),
            @ApiResponse(responseCode = "404", description = "Operação não encontrada"),
            @ApiResponse(responseCode = "503", description = "Servidor ocupado, tente novamente em instantes")
    })
    @GetMapping("/{id}/report/v2")
    ResponseEntity<byte[]> getChecklistReportV2(
            @Parameter(
                    description = "ID da ChecklistOperation",
                    required = true
            )
            @PathVariable Long id
    );
}