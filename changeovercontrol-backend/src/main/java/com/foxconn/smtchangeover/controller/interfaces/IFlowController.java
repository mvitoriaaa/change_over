package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.UseToDTO;
import com.foxconn.smtchangeover.dto.UserResponsibilityDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import com.foxconn.smtchangeover.dto.WahaGroupDTO;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_FLOW)
public interface IFlowController {

    @Operation(
            summary = "Buscar todos os fluxos",
            description = "Retorna lista paginada de fluxos, filtrando por palavra-chave se fornecida"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de fluxos recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = FlowDTO.Response.class)))
    })
    @GetMapping
    ResponseEntity<Page<FlowWithDepartmentsAndItemsResponseDTO>> getAllFlows(
            @ParameterObject
            FlowFilterTerms filters,

            @ParameterObject Pageable pageable
    );

    @Operation(
            summary = "Buscar fluxo de  por ID",
            description = "Retorna um fluxo específico com seus itens"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fluxo encontrado",
                    content = @Content(schema = @Schema(implementation = FlowDTO.ResponseWithItems.class)))
    })
    @GetMapping("/{id}")
    ResponseEntity<FlowDTO.ResponseWithItems> getFlowWithItensById(
            @Parameter(description = "ID do fluxo", required = true)
            @PathVariable Long id
    );

    @Operation(
            summary = "Criar um novo fluxo",
            description = """
                    Cria um novo fluxo com os itens especificados.
                    
                    Valores aceitos para useTo: CHECKLIST, FAI, CHANGE_OVER_REPORT, AUTO_SCALE
                    
                    Valores aceitos para responsibility: APPROVE, OBSERVER, MANAGER, COORDINATOR, TECHNICIAN
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fluxo criado com sucesso",
                    content = @Content(schema = @Schema(implementation = FlowDTO.ResponseWithItems.class)))
    })
    @PostMapping
    ResponseEntity<FlowDTO.ResponseWithItems> createFlow(
            @Parameter(description = "Dados do fluxo a ser criado", required = true)
            @RequestBody FlowCreateWithItemsRequestDTO request
    );

    @Operation(
            summary = "Atualizar um fluxo",
            description = """
                    Atualiza um fluxo existente com os dados fornecidos"
                    
                    Valores aceitos para useTo: CHECKLIST, FAI, CHANGE_OVER_REPORT, AUTO_SCALE
                    
                    Valores aceitos para responsibility: APPROVE, OBSERVER, MANAGER, COORDINATOR, TECHNICIAN
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fluxo atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = FlowDTO.ResponseWithItems.class)))
    })
    @PutMapping("/{id}")
    ResponseEntity<FlowDTO.ResponseWithItems> updateFlow(
            @Parameter(description = "ID do fluxo", required = true)
            @PathVariable(name = "id") Long id,

            @Parameter(description = "Dados de atualização do fluxo", required = true)
            @RequestBody FlowUpdateWithItemsRequestDTO updateRequest
    );

    @Operation(
            summary = "Deletar fluxo",
            description = "Deleta um fluxo  pelo ID"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fluxo deletado com sucesso")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteFlow(
            @Parameter(description = "ID do fluxo", required = true)
            @PathVariable(name = "id") Long id
    );

    @Operation(
            summary = "Obter lista de usos",
            description = "Retorna lista de 'Use To' disponíveis para os fluxos, para escalada automática use `isChecklist` como false"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de usos recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = UseToDTO.class, type = "array")))
    })
    @GetMapping("/use-to-list")
    ResponseEntity<List<UseToDTO>> getUseToList(
            @Parameter(description = "Condição que define a lista retornada pela API")
            @RequestParam(required = true, name = "isChecklist") Boolean isChecklist
    );

    @Operation(
            summary = "Obter lista responsabilidades",
            description = "Retorna lista de 'UserResponsibility' disponíveis para os fluxos, para escalada automática use `isChecklist` como false"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de usos recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = UserResponsibilityDTO.class, type = "array")))
    })
    @GetMapping("/responsibility-list")
    ResponseEntity<List<UserResponsibilityDTO>> getUserResponsibilityList(
            @Parameter(description = "Condição que define a lista retornada pela API")
            @RequestParam(required = true, name = "isChecklist") Boolean isChecklist
    );

    @Operation(
            summary = "Buscar histórico do fluxo",
            description = "Retorna o histórico de alterações do fluxo, incluindo criação, atualizações, adição de membros e sinalizações de ausência"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Histórico recuperado com sucesso")
    })
    @GetMapping("/{id}/history")
    ResponseEntity<Page<HistoryDTO>> getFlowHistory(
            @Parameter(description = "ID do fluxo", required = true)
            @PathVariable(name = "id") Long id,
            @ParameterObject Pageable pageable
    );

    @Operation(
            summary = "Listar grupos de mensageria do WAHA",
            description = "Retorna os grupos disponíveis na API do WAHA para seleção ao configurar um fluxo de escalada automática"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de grupos recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = WahaGroupDTO.class, type = "array")))
    })
    @GetMapping("/waha-groups")
    ResponseEntity<List<WahaGroupDTO>> getWahaGroups();
}