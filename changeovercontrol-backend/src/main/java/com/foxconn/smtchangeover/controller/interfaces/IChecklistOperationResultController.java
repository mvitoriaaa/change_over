package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.checklist.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = SwaggerConfig.TAG_CHECK_LIST_OPERATION)
public interface IChecklistOperationResultController {
    @Operation(
            summary = "Iniciar execução de um item de checklist",
            description = "Registra o horário de início da execução de um item específico do checklist. " +
                    "O item não pode ter sido iniciado anteriormente."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Item iniciado com sucesso",
                    content = @Content(
                            schema = @Schema(implementation = ChecklistOperationResultResponseDTO.class)
                    )
            )
    })
    @PatchMapping("/start/{id}")
    public ResponseEntity<ChecklistOperationResultResponseDTO> startChecklistOperation(
            @Parameter(
                    description = "ID do resultado do item de checklist",
                    required = true
            )
            @PathVariable Long id
    );

    @Operation(
            summary = "Atualizar resposta de item de checklist",
            description = "Atualiza uma resposta de um item de checklist, permitindo adicionar " +
                    "valor e ocorrências. Apenas novas ocorrências serão adicionadas, " +
                    "ocorrências já existentes serão ignoradas."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Resposta atualizado com sucesso",
                    content = @Content(
                            schema = @Schema(implementation = ChecklistOperationResultResponseDTO.class)
                    )
            )
    })
    @PatchMapping("/{id}")
    public ResponseEntity<ChecklistOperationResultResponseDTO> updateChecklistOperationResult(
            @Parameter(
                    description = "ID da resposta do item do checklist",
                    required = true
            )
            @PathVariable Long id,
            @Parameter(
                    description = "Dados para atualização do resultado",
                    required = true
            )
            @Valid @RequestBody ChecklistOperationResultRequestDTO result
    );

    @Operation(
            summary = "Criar ocorrência para resposta de item de checklist",
            description = "Cria um nova ocorrêcia associada a uma resposta de item específico do checklist"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Ocorrência criada com sucesso",
                    content = @Content(
                            schema = @Schema(implementation = CheckListOperationResultReportResponseDTO.class)
                    )
            )
    })
    @PostMapping("/{id}/report")
    public ResponseEntity<CheckListOperationResultReportResponseDTO> createChecklistOperationResultReport(
            @Parameter(
                    description = "ID da resposta do item de checklist",
                    required = true
            )
            @PathVariable Long id,
            @Parameter(
                    description = "Dados do report a ser criado",
                    required = true
            )
            @Valid @RequestBody CheckListOperationResultReportRequestDTO report
    );


}

