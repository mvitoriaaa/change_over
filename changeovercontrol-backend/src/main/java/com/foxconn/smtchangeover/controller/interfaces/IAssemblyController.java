
package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.ErrorResponse;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.assembly.*;
import com.foxconn.smtchangeover.dto.assemblyView.AssemblyViewResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = SwaggerConfig.TAG_ASSEMBLY)
public interface IAssemblyController {

    // GET /api/assembly
    @Operation(summary = "Busca a lista de Montagens", description = "Realiza busca e filtragem das montagens no banco.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada com sucesso."
            )
    })
    @Parameters({
            @Parameter(name = "partNumber", description = "Filtro por Part Number", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "status", description = "Filtro por Status da Montagem", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "smtLine", description = "Filtro por Linha SMT", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
    })
    @GetMapping
    ResponseEntity<Page<AssemblyViewResponseDTO>> getByFilters(
            @Parameter(hidden = true)
            @RequestParam MultiValueMap<String, String> filters,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @ParameterObject Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // POST /api/assembly/start
    @Operation(summary = "Inicia a Montagem", description = "Muda o status da Assembly de NOT_STARTED para IN_PROGRESS.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Montagem iniciada com sucesso."
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Work Order ou Assembly não encontrada."
            )
    })
    @PostMapping("start")
    ResponseEntity<Void> startAssembly(
            @Valid @RequestBody AssemblyStartRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // POST /api/assembly/pause
    @Operation(summary = "Pausa a Montagem", description = "Muda o status da Assembly de IN_PROGRESS para PAUSED.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Montagem pausada com sucesso.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AssemblyResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Erro ao mudar de status, mudança não permitida.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping("pause")
    ResponseEntity<Void> pauseAssembly(
            @Valid
            @RequestBody
            AssemblyPauseRquestDTO assemblyPaused
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // POST /api/assembly/resume/{id}
    @Operation(summary = "Pausa a Montagem", description = "Muda o status da Assembly de PAUSED para IN_PROGRESS.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Montagem pausada com sucesso.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AssemblyResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Erro ao mudar de status, mudança não permitida.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PatchMapping("resume/{id}")
    ResponseEntity<Void> resumeAssembly(
            @PathVariable("id") Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // POST /api/assembly/finish
    @Operation(summary = "Finaliza a Montagem", description = "Muda o status da Assembly para COMPLETED.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Montagem finalizada com sucesso.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AssemblyResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Montagem não está em IN_PROGRESS ou falta justificativa."
            )
    })
    @PostMapping("finish")
    ResponseEntity<AssemblyResponseDTO> finishAssembly(
            @Valid @RequestBody AssemblyFinishRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // POST /api/assembly/{assemblyId}/reset
    @Operation(summary = "Reseta a Montagem", description = "Muda o status para NOT_STARTED e limpa os tempos de início/fim.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Montagem resetada com sucesso."
            )
    })
    @PostMapping("{assemblyId}/reset")
    ResponseEntity<AssemblyResponseDTO> resetAssembly(
            @PathVariable Long assemblyId,
            @RequestParam String managerUsername
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // PUT /api/assembly/material-percentage
    @Operation(summary = "Atualiza percentual de material recebido", description = "Atualiza o percentual de material com base na entrega do TR (evento assíncrono).")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Percentual atualizado com sucesso."
            )
    })
    @PutMapping("material-percentage")
    ResponseEntity<AssemblyResponseDTO> updateMaterialReceivedPercentage(
            @RequestParam Long workOrderId,
            @RequestParam Integer percentage
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/assembly/work-order/{workOrderId}
    @Operation(summary = "Busca Assembly por Work Order ID")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Assembly encontrada."
            )
    })
    @GetMapping("work-order/{workOrderId}")
    ResponseEntity<AssemblyResponseDTO> getAssemblyByWorkOrderId(
            @PathVariable Long workOrderId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/assembly/part-numbers
    @Operation(summary = "Busca todos os Part Numbers distintos das Montagens em progresso", description = "Usado para filtros.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada com sucesso.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AssemblyPartNumberDTO.class) // Usando AssemblyPartNumberDTO
                    )
            )
    })
    @GetMapping("part-numbers")
    ResponseEntity<List<AssemblyPartNumberDTO>> getAllPartNumbers();

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/assembly/smt-lines
    @Operation(summary = "Busca todas as Linhas SMT distintas das Montagens em progresso", description = "Usado para filtros.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada com sucesso."
            )
    })
    @GetMapping("smt-lines")
    ResponseEntity<List<AssemblySmtLineDTO>> getAllSmtLines();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Busca histórico unificado por Work Order ID",
            description = "Retorna histórico combinado da Work Order e Assembly (material recebido, início e fim de montagem) baseado no Work Order ID. Usado para exibir histórico na tela de visualização."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Histórico retornado com sucesso.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = HistoryDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Work Order não encontrada."
            )
    })
    @GetMapping("/assembly-history/{workOrderId}")
    ResponseEntity<Page<HistoryDTO>> getAssemblyHistoryEvents(
            @Parameter(description = "ID da Work Order para buscar o histórico")
            @PathVariable Long workOrderId,

            Pageable pageable
    );
}