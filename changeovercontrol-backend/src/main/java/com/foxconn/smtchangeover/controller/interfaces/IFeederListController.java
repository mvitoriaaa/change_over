package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListRequestDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = SwaggerConfig.TAG_FEEDER)
public interface IFeederListController {

    // POST /api/feeder-list
    @Operation(summary = "Upload de Feeder List", description = "Faz upload de um arquivo de Feeder List")
    @ApiResponses(value = {
            // --- RESPOSTA 200 (Sucesso) ---
            @ApiResponse(
                    responseCode = "200",
                    description = "Arquivo enviado com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = FeederListResponseDTO.class)
                    )
            )
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<FeederListResponseDTO> createFeederList(
            @Parameter(description = "JSON")
            @ModelAttribute(value = "feeder_list") FeederListRequestDTO feederList
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/feeder-list
    @Operation(summary = "Busca uma lista de Feeder List", description = "Realiza uma busca de Feeder List no banco para exibir no front")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Arquivo enviado com sucesso"
            )
    })
    @Parameters({
            @Parameter(name = "partNumber", description = "Filtro por Part Number", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
    })
    @GetMapping
    ResponseEntity<Page<FeederListResponseDTO>> getByFilters(
            @Parameter(hidden = true)
            @RequestParam MultiValueMap<String, String> filters,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @org.springdoc.core.annotations.ParameterObject Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/feeder-list/history/{partNumber}
    @Operation(summary = "Busca o histórico de um Feeder List", description = "Busca o histórico de um Feeder List")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca foi realizada com sucesso"
            )
    })
    @GetMapping("history/{partNumber}")
    ResponseEntity<Page<HistoryDTO>> getFeederListHistoryById(
            @PathVariable String partNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(size = 3) Pageable pageable
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    // GET /api/feeder-list/get-part-numbers
    @Operation(summary = "Busca os part numbers pertencentes os Feeder Lists")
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
}