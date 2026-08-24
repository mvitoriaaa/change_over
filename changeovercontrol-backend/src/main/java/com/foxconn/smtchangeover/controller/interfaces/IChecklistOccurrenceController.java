package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceRequestDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_CHECKLIST_OCCURRENCE)
public interface IChecklistOccurrenceController {

    @Operation(
            summary = "Criar ocorrência",
            description = "Registra uma nova ocorrência vinculada a um item de checklist."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Ocorrência criada com sucesso"),
            @ApiResponse(responseCode = "404", description = "ChecklistItens não encontrado")
    })
    @PostMapping
    ResponseEntity<ChecklistOccurrenceResponseDTO> create(
            @Valid @RequestBody ChecklistOccurrenceRequestDTO dto
    );

    @Operation(
            summary = "Buscar ocorrência por ID",
            description = "Retorna os dados de uma ocorrência específica com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ocorrência encontrada"),
            @ApiResponse(responseCode = "404", description = "Ocorrência não encontrada")
    })
    @GetMapping("/{id}")
    ResponseEntity<ChecklistOccurrenceResponseDTO> getById(
            @Parameter(description = "ID da ocorrência", required = true)
            @PathVariable Long id
    );

    @Operation(
            summary = "Atualizar ocorrência",
            description = "Atualiza os dados de uma ocorrência existente com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ocorrência atualizada com sucesso"),
            @ApiResponse(responseCode = "404", description = "Ocorrência ou ChecklistItens não encontrado")
    })
    @PutMapping("/{id}")
    ResponseEntity<ChecklistOccurrenceResponseDTO> update(
            @Parameter(description = "ID da ocorrência a ser atualizada", required = true)
            @PathVariable Long id,
            @Valid @RequestBody ChecklistOccurrenceRequestDTO dto
    );

    @Operation(
            summary = "Deletar ocorrência",
            description = "Remove uma ocorrência existente com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Ocorrência removida com sucesso"),
            @ApiResponse(responseCode = "404", description = "Ocorrência não encontrada")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(
            @Parameter(description = "ID da ocorrência a ser removida", required = true)
            @PathVariable Long id
    );

    @Operation(
            summary = "Buscar ocorrências por resultado de operação",
            description = "Retorna todas as ocorrências vinculadas a um resultado de operação de checklist específico."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de ocorrências retornada com sucesso"),
            @ApiResponse(responseCode = "404", description = "ChecklistOperationResult não encontrado")
    })
    @GetMapping("/checklist-operation-result/{checklistOperationResultId}")
    ResponseEntity<Page<ChecklistOccurrenceResponseDTO>> getAllByChecklistOperationResultId(
            @Parameter(description = "ID do resultado de operação", required = true)
            @PathVariable Long checklistOperationResultId,
            Pageable pageable
    );
}
