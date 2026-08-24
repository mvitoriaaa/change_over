package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsResponseDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.Post;
import com.foxconn.smtchangeover.model.UserRegistration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = SwaggerConfig.TAG_CHECK_LIST)
public interface IChecklistController {

    @Operation(
            summary = "Alterar status do Checklist",
            description = "Atualiza o status de um checklist existente com base no ID fornecido e retorna o checklist atualizado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Checklist atualizado com sucesso")
    })
    @PutMapping("/{id}/status")
    ResponseEntity<ChecklistResponseDTO> updateStatus(
            @Parameter(description = "ID do checklist a ser atualizado", required = true)
            @PathVariable Long id,
            @Valid @RequestParam Boolean status
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Buscar Checklist com Itens",
            description = "Retorna um checklist baseado no ID fornecido, juntamente com seus itens relacionados e informações agregadas (Post e Departamento)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Checklist com itens retornado com sucesso"),
    })
    @GetMapping("/{id}/itens")
    ResponseEntity<ItensChecklistSummaryResponseDTO> findChecklistWithItens(
            @Parameter(description = "ID do checklist a ser buscado", required = true)
            @PathVariable Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Buscar checklists aprovados para visualização/execução",
            description = "Retorna checklists aprovados e habilitados. Se o nome do template for informado, aplica filtro; se não for informado, retorna todos os checklists válidos."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "ok"),
    })
    @GetMapping("/approved-templates")
    ResponseEntity<List<ChecklistResponseDTO>> findApprovedTemplates();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar todos os Posto/Processo",
            description = "Retorna uma lista de todos os registros de posts cadastrados, sem paginação."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de posts retornada com sucesso"),
    })
    @GetMapping("/posts")
    ResponseEntity<List<Post>> getPosts();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Associar um fluxo de aprovação ao Checklist",
            description = "Vincula um fluxo de aprovação existente a um checklist específico, baseado nos IDs fornecidos, e retorna o checklist atualizado com o fluxo de aprovação associado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Checklist atualizado com sucesso"),
    })
    @PutMapping("/{checklistId}/approval/{approvalId}")
    ResponseEntity<ItensChecklistSummaryResponseDTO> setChecklistApproval(
            @Parameter(description = "ID do checklist a ser atualizado", required = true)
            @PathVariable Long checklistId,

            @Parameter(description = "ID do fluxo de aprovação a ser associado", required = true)
            @PathVariable Long approvalId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar todos os Departamentos/Area",
            description = "Retorna uma lista de todos os registros de departamentos cadastrados, sem paginação."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de departamentos retornada com sucesso"),
    })
    @GetMapping("/departments")
    ResponseEntity<List<DepartmentDTO>> getDepartments();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar todos os Fluxos de Aprovação do Checklist",
            description = "Retorna uma lista de todos os fluxos de aprovação cadastrados, sem paginação."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de fluxos de aprovação retornada com sucesso"),
    })
    @GetMapping("/approvals")
    ResponseEntity<List<UserRegistration>> getChecklistApprovals();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Criar um checklist",
            description = "Realiza a criação de um Checklist no banco de dados."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Checklist criado com sucesso")
    })
    @PostMapping()
    ResponseEntity<Checklist> createChecklist(@Valid @RequestBody ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> dto);

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Duplicar Checklist",
            description = "Cria uma cópia de um checklist existente com base no ID fornecido. A duplicação inclui todos os itens e dependências associadas ao checklist original.",
            tags = {SwaggerConfig.TAG_CHECK_LIST}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Checklist duplicado com sucesso", content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = ChecklistFullDTO.class))
            }),
            @ApiResponse(responseCode = "404", description = "Checklist não encontrado",
                    content = @Content(mediaType = "application/json"))
    })
    @PostMapping("/duplicate/{id}")
    ResponseEntity<ChecklistFullDTO> duplicateChecklist(
            @Parameter(description = "ID do checklist a ser duplicado", required = true)
            @PathVariable Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Associar SubItem ao ChecklistItem",
            description = "Cria e associa um SubItem a um ChecklistItem específico baseado no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "SubItem associado com sucesso e retornado."),
            @ApiResponse(responseCode = "400", description = "Os dados fornecidos estão inválidos."),
            @ApiResponse(responseCode = "404", description = "ChecklistItem não encontrado.")
    })
    @PostMapping("/itens/{checklistItemId}/sub-itens")
    ResponseEntity<SubItensResponseDTO> associateSubItemToChecklistItem(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do SubItem a ser associado, contendo a descrição obrigatória.",
                    required = true,
                    content = @Content(schema = @Schema(implementation = SubItemRequestDTO.class))
            )
            @Valid @RequestBody SubItemRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar SubItens de um ChecklistItem",
            description = "Retorna todos os SubItens associados a um determinado ChecklistItem baseado no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de SubItens retornada com sucesso."),
            @ApiResponse(responseCode = "404", description = "ChecklistItem não encontrado.")
    })
    @GetMapping("/itens/{checklistItemId}/sub-itens")
    ResponseEntity<List<SubItensResponseDTO>> getSubItensByChecklistItem(
            @Parameter(description = "ID do ChecklistItem cujos SubItens deseja listar", required = true)
            @PathVariable Long checklistItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Cadastrar Recurso",
            description = "Cria um novo recurso no sistema com base na descrição fornecida."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Recurso cadastrado com sucesso e retornado."),
            @ApiResponse(responseCode = "400", description = "Os dados fornecidos estão inválidos.")
    })
    @PostMapping("/resources")
    ResponseEntity<ResourceResponseDTO> createResource(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados para criação do recurso, contendo descrição obrigatória.",
                    required = true
            )
            @Valid @RequestBody ResourceRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar Recursos",
            description = "Retorna uma lista com todos os recursos cadastrados no sistema."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de recursos retornada com sucesso.")
    })
    @GetMapping("/resources")
    ResponseEntity<List<ResourceResponseDTO>> getAllResources();

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Cadastrar ResourceItems",
            description = "Cria um relacionamento entre um recurso e itens de checklist com uma quantidade definida."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Relacionamento ResourceItems criado com sucesso."),
    })
    @PostMapping("/resource-items")
    ResponseEntity<ResourceItemsResponseDTO> createResourceItems(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Informações para criar um novo ResourceItems.",
                    required = true
            )
            @Valid @RequestBody ResourceItemsRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Associar Requisito entre ChecklistItens",
            description = "Cria uma relação de dependência entre dois ChecklistItens, indicando que um ChecklistItem depende da conclusão do outro. Retorna o ChecklistItem dependente com sua lista atualizada de requisitos."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Requisito associado com sucesso.", content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = ChecklistItemWithRequirementsDTO.class))
            }),
            @ApiResponse(responseCode = "404", description = "ChecklistItem não encontrado.", content = @Content),
            @ApiResponse(responseCode = "400", description = "Erro de validação ou conflito de requisitos.", content = @Content)
    })
    @PostMapping("/requirements/{dependentChecklistItemId}/{requiredChecklistItemId}")
    ResponseEntity<ChecklistItemWithRequirementsDTO> associateRequirement(
            @Parameter(description = "ID do ChecklistItem que depende de outro", required = true)
            @PathVariable Long dependentChecklistItemId,

            @Parameter(description = "ID do ChecklistItem requerido que será o pré-requisito", required = true)
            @PathVariable Long requiredChecklistItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar Requisitos de um ChecklistItem com detalhes",
            description = "Retorna os detalhes de todos os requisitos associados a um determinado ChecklistItem."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de requisitos retornada com sucesso."),
            @ApiResponse(responseCode = "404", description = "ChecklistItem não encontrado.")
    })
    @GetMapping("/requirements/itens/{checklistItemId}")
    ResponseEntity<ChecklistItemWithRequirementsDTO> getChecklistItemWithRequirements(
            @Parameter(description = "ID do ChecklistItem cujos requisitos serão listados", required = true)
            @PathVariable Long checklistItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Excluir ResourceItem específico",
            description = "Exclui um recurso específico vinculado a algum ChecklistItem no sistema com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "ResourceItem removido com sucesso."),
            @ApiResponse(responseCode = "404", description = "ResourceItem não encontrado com o ID fornecido.")
    })
    @DeleteMapping("/resource-items/{resourceItemId}")
    ResponseEntity<Void> deleteResourceItem(
            @Parameter(description = "ID do ResourceItem que será excluído", required = true)
            @PathVariable Long resourceItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Excluir SubItem de ChecklistItem",
            description = "Exclui um SubItem associado a um determinado ChecklistItem com base nos IDs fornecidos."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "SubItem removido com sucesso."),
            @ApiResponse(responseCode = "404", description = "ChecklistItem ou SubItem não encontrado.")
    })
    @DeleteMapping("/sub-itens/{checklistItemId}/{subItemId}")
    ResponseEntity<Void> deleteSubItemFromChecklistItem(
            @Parameter(description = "ID do ChecklistItem do qual o SubItem será removido", required = true)
            @PathVariable Long checklistItemId,

            @Parameter(description = "ID do SubItem a ser excluído", required = true)
            @PathVariable Long subItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Excluir Recurso",
            description = "Exclui um recurso cadastrado com base no ID fornecido no caminho."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Recurso excluído com sucesso."),
            @ApiResponse(responseCode = "404", description = "Recurso não encontrado para o ID fornecido.")
    })
    @DeleteMapping("/resource/{id}")
    ResponseEntity<Void> deleteResource(
            @Parameter(description = "ID do recurso que será excluído", required = true)
            @PathVariable Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar ResourceItems por ChecklistItem",
            description = "Retorna todos os ResourceItems associados a um ChecklistItem com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de ResourceItems retornada com sucesso."),
            @ApiResponse(responseCode = "404", description = "ChecklistItem não encontrado.")
    })
    @GetMapping("/resource-items/{checklistItemId}")
    ResponseEntity<List<ResourceItemsResponseDTO>> getResourceItemsByChecklistItem(
            @Parameter(description = "ID do ChecklistItem cujos ResourceItems devem ser listados", required = true)
            @PathVariable Long checklistItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Criar item de checklist",
            description = "Cria um novo item associado a um checklist existente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Item de checklist criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Checklist, Post ou Department não encontrado")
    })
    @PostMapping("/itens")
    ResponseEntity<ItensChecklistResponseDTO> createItensChecklist(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do item de checklist a ser criado",
                    required = true
            )
            @Valid @RequestBody ItensChecklistRequestDTO dto
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @PutMapping("/itens")
    @Operation(
            summary = "Atualizar Itens do Checklist",
            description = "Atualiza informações de itens existentes no checklist."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Itens do checklist atualizados com sucesso", content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = ItensChecklistResponseDTO.class))
            }),
    })
    ResponseEntity<ItensChecklistResponseDTO> updateItensChecklist(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Objeto contendo os dados atualizados do item do checklist",
                    required = true
            )
            @Valid @RequestBody ItensChecklistUpdateDTO dto
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @DeleteMapping("/itens/{id}")
    @Operation(
            summary = "Deletar Item do Checklist",
            description = "Remove um item específico de um checklist com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Item do checklist deletado com sucesso"),
    })
    ResponseEntity<Void> deleteItensChecklist(
            @Parameter(description = "ID do item do checklist a ser removido", required = true)
            @PathVariable Long id
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Atualizar Observação do Checklist",
            description = "Permite atualizar o campo `observation` de um checklist existente com base no ID fornecido.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Observação do checklist atualizada com sucesso."),
            }
    )
    @PatchMapping("/{id}/observation")
    ResponseEntity<Void> updateObservation(
            @Parameter(description = "ID do checklist cuja observação será atualizada", required = true)
            @PathVariable Long id,

            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Corpo da requisição contendo a nova observação (máximo de 150 caracteres).",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(example = "{ \"observation\": \"Nova observação...\" }")
                    )
            )
            @RequestBody Map<String, String> requestBody
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Adicionar Comentário a um Item do Checklist",
            description = "Cria um novo comentário associado a um item de checklist. O nome do autor é buscado automaticamente a partir do usuário autenticado.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Comentário criado com sucesso."),
                    @ApiResponse(responseCode = "400", description = "Dados inválidos."),
                    @ApiResponse(responseCode = "404", description = "Item de checklist não encontrado.")
            }
    )
    @PostMapping("/itens/{checklistItemId}/comments")
    ResponseEntity<CommentsItensResponseDTO> addComment(
            @Parameter(description = "ID do item de checklist ao qual o comentário será associado", required = true)
            @PathVariable Long checklistItemId,

            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do comentário a ser criado.",
                    required = true,
                    content = @Content(schema = @Schema(implementation = CommentsItensRequestDTO.class))
            )
            @Valid @RequestBody CommentsItensRequestDTO requestDTO
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Listar Comentários de um Item do Checklist",
            description = "Retorna todos os comentários associados a um determinado item de checklist, ordenados por data de criação."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de comentários retornada com sucesso."),
            @ApiResponse(responseCode = "404", description = "Item de checklist não encontrado.")
    })
    @GetMapping("/itens/{checklistItemId}/comments")
    ResponseEntity<List<CommentsItensResponseDTO>> getComments(
            @Parameter(description = "ID do item de checklist cujos comentários serão listados", required = true)
            @PathVariable Long checklistItemId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Deletar Comentário de um Item do Checklist",
            description = "Remove um comentário específico com base no ID fornecido."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Comentário removido com sucesso."),
            @ApiResponse(responseCode = "404", description = "Comentário não encontrado.")
    })
    @DeleteMapping("/itens/comments/{commentId}")
    ResponseEntity<Void> deleteComment(
            @Parameter(description = "ID do comentário a ser removido", required = true)
            @PathVariable Long commentId
    );

    /*------------------------------------------------------------------------------------------------------------------------*/

    @Operation(
            summary = "Deletar Todos os Comentários de um Item do Checklist",
            description = "Remove todos os comentários associados a um item de checklist. Usado quando o item é editado ou excluído durante o reajuste após uma reprovação, para que o comentário de ajuste não permaneça pendente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Comentários removidos com sucesso.")
    })
    @DeleteMapping("/itens/comments/item/{checklistItemId}")
    ResponseEntity<Void> deleteCommentsByChecklistItem(
            @Parameter(description = "ID do item de checklist cujos comentários serão removidos", required = true)
            @PathVariable Long checklistItemId
    );
}