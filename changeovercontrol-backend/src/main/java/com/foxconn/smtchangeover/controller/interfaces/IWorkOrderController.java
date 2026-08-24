package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.VoidDTO;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderPriorityRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IWorkOrderController {
    // POST /api/work-orders
    @Tag(name = "Work Orders")
    @Operation(summary = "Criar uma nova Work Order", description = "Cria uma nova Work Order no sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Work Order criada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "409", description = "Work Order já existe"),
            @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @PostMapping
    ResponseEntity<WorkOrderResponseDTO> createWorkOrder(@Valid @RequestBody WorkOrderRequestDTO workOrder);

    // GET /api/work-orders/{id}
    @Tag(name = "Work Orders")
    @Operation(summary = "Buscar Work Order por ID", description = "Retorna os dados de uma Work Order específica")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Work Order encontrada"),
            @ApiResponse(responseCode = "404", description = "Work Order não encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping("/{id}")
    ResponseEntity<WorkOrderResponseDTO> getWorkOrderById(@PathVariable Long id);

    // GET /api/work-orders/current-view-tab
    @Tag(name = "Work Orders")
    @Operation(
            summary = "Listar Work Orders ativas",
            description = "Retorna Work Orders com status IN_PROGRESS e CANCELLED (últimas 24h)"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de Work Orders"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping("current-view-tab")
    ResponseEntity<Page<WorkOrderResponseDTO>> getWorkOrderForCurrentViewTab(
            @Parameter(
                    description = "Filtros para busca (ex: status=IN_PROGRESS, partNumber=ABC123)",
                    example = "status=IN_PROGRESS&partNumber=ABC123",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE)
            )
            @RequestParam MultiValueMap<String, String> filtros,

            @Parameter(
                    description = "Palavra-chave para busca em múltiplos campos",
                    example = "ABC123"
            )
            @RequestParam(required = false) String keyword,

            @Parameter(
                    description = "Data de início para filtrar por período (formato ISO 8601)",
                    example = "2023-12-01T00:00:00"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,

            @Parameter(
                    description = "Data de fim para filtrar por período (formato ISO 8601)",
                    example = "2023-12-31T23:59:59"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @ParameterObject Pageable pageable
    );

    // GET /api/work-orders/history-view-tab
    @Tag(name = "Work Orders")
    @Operation(summary = "Histórico de Work Orders", description = "Retorna todas as Work Orders com todos os status")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Histórico de Work Orders")
    })
    @GetMapping("history-view-tab")
    ResponseEntity<Page<WorkOrderResponseDTO>> getWorkOrderForHistoryViewTab(
            @RequestParam MultiValueMap<String, String> filtros,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    );

    // POST /api/work-orders/set-priority
    @Tag(name = "Work Orders")
    @Operation(summary = "Definir prioridade da Work Order", description = "Altera a prioridade de uma Work Order com opção de cascata")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Prioridade alterada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Work Order não encontrada")
    })
    @PostMapping("set-priority")
    ResponseEntity<VoidDTO> setPriority(
            @Valid @RequestBody WorkOrderPriorityRequestDTO workOrderPriorityRequestDTO
    );

    // POST /api/work-orders/cancel-work-order/{id}
    @Tag(name = "Work Orders")
    @Operation(summary = "Cancelar Work Order", description = "Cancela uma Work Order específica")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Work Order cancelada com sucesso"),
            @ApiResponse(responseCode = "404", description = "Work Order não encontrada")
    })
    @PostMapping("cancel-work-order/{id}")
    ResponseEntity<VoidDTO> cancelWorkOrder(@PathVariable Long id);

    // GET /api/work-orders/work-order-history/{id}
    @Tag(name = "Work Orders")
    @Operation(summary = "Histórico de alterações da Work Order", description = "Retorna o histórico de alterações de uma Work Order específica")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Histórico da Work Order"),
            @ApiResponse(responseCode = "404", description = "Work Order não encontrada")
    })
    @GetMapping("work-order-history/{id}")
    ResponseEntity<Page<HistoryDTO>> getWorkOrderHistory(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault(size = 3) Pageable pageable);

    // GET /api/work-orders/get-part-numbers
    @Tag(name = "Work Orders")
    @Operation(summary = "Listar Part Numbers disponíveis", description = "Retorna todos os Part Numbers únicos disponíveis no sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de Part Numbers")
    })
    @GetMapping("/get-part-numbers")
    ResponseEntity<List<PartNumberDTO>> getAllPartNumbers();

    // GET /api/work-orders/get-smt-lines
    @Tag(name = "Work Orders")
    @Operation(summary = "Lista de Smt Lines disponíveis", description = "Retorna todos as Smt Lines únicas disponíveis no sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de Smt Lines")
    })
    @GetMapping("/get-smt-lines")
    ResponseEntity<List<SmtLineDTO>> getAllSmtLines();
}