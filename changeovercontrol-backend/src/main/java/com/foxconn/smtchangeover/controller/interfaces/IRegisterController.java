package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtRequestDTO;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtResponseDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.model.LineSmt;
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

@Tag(name = "Register")
public interface IRegisterController {

    @Operation(summary = "Adicionar Linha Smt",
            description = "Cadastrar linha Smt que ira compor o checklist")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Linhe Smt criada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @PostMapping
    ResponseEntity<LineSmtResponseDTO> createLineSmt(@Valid @RequestBody LineSmtRequestDTO lineSmtRequestDTO);


    @Operation(summary = "Listar todas as Linhas SMT",
            description = "Retorna uma lista com todas as linhas SMT cadastradas no sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de linhas SMT retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/smtLine")
    ResponseEntity<List<LineSmt>> getLineSmt();

    @Operation(
            summary = "Listar todos os Fluxos de Aprovação",
            description = "Retorna uma lista com todos os fluxos de aprovação cadastrados no sistema. " +
                    "Quando `onlyWithRegistrations=true`, retorna apenas os fluxos que possuem ao menos um usuário incluído."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de fluxos de aprovação retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/approvalFlow")
    ResponseEntity<List<FlowDTO.ResponseWithItems>> getApprovalFlow(
            @Parameter(
                    description = "Quando `true`, retorna apenas os fluxos que possuem ao menos um membro cadastrado. " +
                            "Quando `false` (padrão), retorna todos os fluxos independente de terem usuários incluídos.",
                    example = "false"
            )
            @RequestParam(required = false, defaultValue = "false") boolean onlyWithRegistrations,
            @Parameter(description = "Filtra fluxos por useTo (ex.: CHECKLIST, AUTO_SCALE)")
            @RequestParam(name = "useTo", required = false) UseToEnum useTo,

            @Parameter(description = "Quando true, retorna apenas fluxos habilitados")
            @RequestParam(name = "onlyEnabled", defaultValue = "false") boolean onlyEnabled
    );

    @Operation(summary = "Criar recurso",
            description = "Cria um novo recurso com a descrição informada")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Recurso criado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
    })
    @PostMapping("/resource")
    ResponseEntity<ResourceResponseDTO> createResource(@Valid @RequestBody ResourceRequestDTO dto);

    @Operation(summary = "Pesquisar recursos por descrição",
            description = "Retorna página de recursos filtrados por descrição (busca parcial), ordenados alfabeticamente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de recursos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
    })
    @GetMapping("/resource")
    ResponseEntity<Page<ResourceResponseDTO>> searchResource(
            @Parameter(description = "Termo de busca para filtrar pela descrição do recurso")
            @RequestParam(required = false, defaultValue = "") String description,
            Pageable pageable);

    @Operation(summary = "Ativar ou desativar um recurso",
            description = "Alterna o status de habilitado/desabilitado de um recurso pelo seu ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status do recurso atualizado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Recurso não encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
    })
    @PatchMapping("/resource/{id}/toggle-enable")
    ResponseEntity<ResourceResponseDTO> toggleResourceEnable(
            @Parameter(description = "ID do recurso") @PathVariable Long id);

    @Operation(summary = "Atualizar descrição de um recurso",
            description = "Atualiza a descrição de um recurso existente pelo seu ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recurso atualizado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
    })
    @PutMapping("/resource/{id}")
    ResponseEntity<ResourceResponseDTO> updateResource(
            @Parameter(description = "ID do recurso") @PathVariable Long id,
            @Valid @RequestBody ResourceRequestDTO dto);

    @Operation(summary = "Listar recursos desativados",
            description = "Retorna página de recursos com enable=false filtrados por descrição (busca parcial), ordenados alfabeticamente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de recursos desativados retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
    })
    @GetMapping("/resource/disabled")
    ResponseEntity<Page<ResourceResponseDTO>> listDisabledResources(
            @Parameter(description = "Termo de busca para filtrar pela descrição do recurso")
            @RequestParam(required = false, defaultValue = "") String description,
            Pageable pageable);
}

