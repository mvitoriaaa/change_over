package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.bom.BomCreationRequestDTO;
import com.foxconn.smtchangeover.dto.bom.BomPartNumberDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

public interface IBomController {
    // POST /api/boms/upload
    @Tag(name = "BOM")
    @Operation(summary = "Upload de arquivo BOM (Sistema Externo)", description = "Faz upload de um arquivo BOM a partir de um sistema externo. Cada upload é salvo como uma nova versão.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "BOM criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Requisição inválida"),
            @ApiResponse(responseCode = "409", description = "Conflito: BOM já existe")
    })
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<BomResponseDTO> receiveBomFromExternalSystemWithFile(
            @Valid @ModelAttribute("bom") BomCreationRequestDTO bomExternalFormRequestDTO
    );

    @Tag(name = "BOM")
    @Operation(summary = "Download de arquivo BOM", description = "Faz download de um arquivo BOM específico por seu ID interno.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Arquivo BOM"),
            @ApiResponse(responseCode = "404", description = "BOM não encontrada")
    })
    @GetMapping("/{bomId}/download")
    ResponseEntity<byte[]> downloadBomFile(@PathVariable Long bomId);

    @Tag(name = "BOM")
    @Operation(summary = "Listar BOMs atuais", description = "Lista todas as BOMs atuais com suporte a filtros e paginação")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de BOMs retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de requisição inválidos")
    })
    @GetMapping("/current")
    @Parameters({
            @Parameter(name = "keyword", description = "Filtro por Part Number", in = ParameterIn.QUERY, schema = @Schema(type = "string")),
    })
    ResponseEntity<Page<BomResponseDTO>> listCurrentBoms(
            @RequestParam(required = false) MultiValueMap<String, String> filters,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDateTime endDate,
            @ParameterObject Pageable pageable
    );

    @Tag(name = "BOM")
    @Operation(summary = "Histórico de versões da BOM", description = "Retorna o histórico de versões de uma BOM específica")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Histórico retornado com sucesso"),
            @ApiResponse(responseCode = "404", description = "BOM não encontrada")
    })
    @GetMapping("/version-history/{bomId}")
    ResponseEntity<Page<HistoryDTO>> getBomVersionHistoryByBomId(
            @PathVariable Long bomId,
            @ParameterObject Pageable pageable
    );

    @Tag(name = "BOM")
    @Operation(summary = "Listar Part Numbers", description = "Retorna uma lista de todos os Part Numbers distintos")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de Part Numbers retornada com sucesso")
    })
    @GetMapping("/part-numbers")
    ResponseEntity<List<BomPartNumberDTO>> getAllDistinctPartNumbers();

}