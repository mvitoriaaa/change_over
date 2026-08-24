package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@Tag(name = SwaggerConfig.TAG_ABSENCE_SIGN)
public interface IAbsenceSignController {

    @Operation(
            summary = "Buscar todas as ausências de um usuário em um fluxo",
            description = """
                    Retorna lista paginada de ausências filtradas por registrationId (usuário no fluxo).
                    
                    Filtros disponíveis:
                    - keyword: Busca por nome e matrícula nos registros temporários
                    - whatsapp: Filtro por WhatsApp nos registros temporários  
                    - email: Filtro por email nos registros temporários
                    - startDate: Filtro por data de início (formato ISO 8601)
                    - endDate: Filtro por data de fim (formato ISO 8601)
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de ausências recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = AbsenceSignDTO.Response.class)))
    })
    @GetMapping
    ResponseEntity<Page<AbsenceSignResponseWithRegistrationsDTO>> getAllAbsenceSigns(
            @Parameter(description = "Filtros adicionais para busca", required = true)
            @RequestParam(required = true) MultiValueMap<String, String> filters,

            @Parameter(
                    description = "Palavra-chave para busca por nome e matrícula nos registros temporários",
                    example = "João Silva"
            )
            @RequestParam(required = false, name = "keyword") String keyword,

            @Parameter(description = "ID do registro de usuário para filtrar as ausências", required = true)
            @RequestParam(required = true, name = "registrationId") Long registrationId,

            @ParameterObject Pageable pageable
    );

    @Operation(
            summary = "Buscar ausência por ID",
            description = "Retorna uma ausência específica com seus registros associados"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ausência encontrada",
                    content = @Content(schema = @Schema(implementation = AbsenceSignResponseWithRegistrationsDTO.class))),
    })
    @GetMapping("/{id}")
    ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> getAbsenceSignById(
            @Parameter(description = "ID da ausência", required = true)
            @PathVariable(name = "id") Long id
    );

    @Operation(
            summary = "Criar uma nova ausência",
            description = "Cria uma nova ausência com os registros especificados"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ausência criada com sucesso",
                    content = @Content(schema = @Schema(implementation = AbsenceSignResponseWithRegistrationsDTO.class))),
    })
    @PostMapping
    ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> createAbsenceSign(
            @Parameter(description = "Dados da ausência a ser criada", required = true)
            @RequestBody AbsenceSignRequestWithRegistrationsDTO request
    );

    @Operation(
            summary = "Atualizar uma ausência",
            description = "Atualiza uma ausência existente com os dados fornecidos"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ausência atualizada com sucesso",
                    content = @Content(schema = @Schema(implementation = AbsenceSignResponseWithRegistrationsDTO.class))),
    })
    @PutMapping("/{id}")
    ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> updateAbsenceSign(
            @Parameter(description = "ID da ausência", required = true)
            @PathVariable(name = "id") Long id,

            @Parameter(description = "Dados de atualização da ausência", required = true)
            @RequestBody AbsenceSignDTO.UpdateWithRegistrations updateRequest
    );

    @Operation(
            summary = "Deletar ausência",
            description = "Deleta uma ausência pelo ID"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Ausência deletada com sucesso")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteAbsenceSign(
            @Parameter(description = "ID da ausência", required = true)
            @PathVariable(name = "id") Long id
    );
}