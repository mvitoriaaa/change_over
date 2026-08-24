package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.trItem.TrItemDeliveryRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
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

@Tag(name = SwaggerConfig.TAG_TR_ITEM)
public interface ITrItemController {

    @Operation(
            summary = "Criar um TR",
            description = "Realiza a criação de um TR no banco de dados."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Criado com sucesso"
            )
    })
    @PostMapping
    ResponseEntity<TrItemResponse> createTrItem(@Valid @RequestBody TrItemRequest trItemRequest);

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Busca uma lista de TR para a aba atual",
            description = "Realiza uma busca de TR no banco para exibir no front na aba de atual"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada"
            )
    })
    @Parameters({
            @Parameter(name = "partNumbers", description = "Filtro por Part Number da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "priorities", description = "Filtro pela prioridade da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "smtLines", description = "Filtro pela linha SMT da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "statuses", description = "Filtro por status do Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
    })
    @GetMapping("current-view-tab")
    ResponseEntity<Page<TrItemResponse>> getAllTrItemsToCurrentViewTab(
            @Parameter(hidden = true)
            @RequestParam MultiValueMap<String, String> filters,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @org.springdoc.core.annotations.ParameterObject Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Busca uma lista de TR para a aba histórico",
            description = "Realiza uma busca de TR no banco para exibir no front na aba de histórico"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada"
            )
    })
    @Parameters({
            @Parameter(name = "partNumbers", description = "Filtro por Part Number da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "priorities", description = "Filtro pela prioridade da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "smtLines", description = "Filtro pela linha SMT da Work Order associada ao Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
            @Parameter(name = "statuses", description = "Filtro por status do Tr", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
    })
    @GetMapping("history-view-tab")
    ResponseEntity<Page<TrItemResponse>> getAllTrItemsToHistoryViewTab(
            @Parameter(hidden = true)
            @RequestParam MultiValueMap<String, String> filters,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @org.springdoc.core.annotations.ParameterObject Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Atualiza a porcentagem de material separado",
            description = "Atualiza a porcentagem de material num Tr"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Atualização realizada"
            )
    })
    @PutMapping("update-percentage-separation/{id}")
    ResponseEntity<TrItemResponse> startTrItemSeparation(@PathVariable Long id);

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Realiza a entrega do material",
            description = "Realiza a entrega do material separado para um Tr"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Entrega realizada"
            )
    })
    @PutMapping("delivery")
    ResponseEntity<TrItemResponse> delivery(@Valid @RequestBody TrItemDeliveryRequest trItemDeliveryRequest);

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Busca uma lista de Part Number",
            description = "Realiza uma busca de Part Number cadastrados para popular o filtro"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada"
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
            summary = "Busca o histórico de um Tr",
            description = "Busca o histórico de um Tr"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca realizada"
            )
    })
    @GetMapping("history/{WorkOderSapNumber}")
    ResponseEntity<Page<HistoryDTO>> getTrItemHistoryById(
            @PathVariable String WorkOderSapNumber,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault Pageable pageable
    );
}