package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_USERS, description = "Gerenciamento de usuários do sistema")
public interface IUserController {

    @Operation(summary = "Criar usuário", description = "Cria um novo usuário no sistema")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class))),
            @ApiResponse(responseCode = "409", description = "Username já cadastrado")
    })
    @PostMapping
    ResponseEntity<UserDTO.Response> create(@Valid @RequestBody UserDTO.Request request);

    @Operation(
            summary = "Buscar usuário logado",
            description = "Retorna os dados do usuário logado no sistema"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário retornado com sucesso",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class)))
    })
    @GetMapping("/self")
    ResponseEntity<UserDTO.Response> findSelfUser();

    @Operation(
            summary = "Listar usuários",
            description = "Retorna lista paginada de usuários (retorna vazio caso keyword não seja preenchido). " +
                    "Filtros disponíveis: registrationnumber, fullName, corporateemail, status, roleid, departmentname e departmentdescription"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class)))
    })
    @GetMapping
    ResponseEntity<Page<UserDTO.Response>> findAll(
            @RequestParam(required = true) MultiValueMap<String, String> filters,
            @Parameter(description = "Palavra-chave para busca por nome ou matrícula", example = "admin")
            @RequestParam(required = false, name = "keyword") String keyword,
            @ParameterObject Pageable pageable
    );

    @Operation(summary = "Buscar usuário por ID", description = "Retorna um usuário específico pelo seu ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário encontrado",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @GetMapping("/{registrationNumber}")
    ResponseEntity<UserDTO.Response> findById(
            @Parameter(description = "Matrícula do usuário", required = true) @PathVariable String registrationNumber
    );

    @Operation(summary = "Atualizar usuário", description = "Atualiza os dados de um usuário existente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Usuário atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PutMapping("/{registrationNumber}")
    ResponseEntity<UserDTO.Response> update(
            @Parameter(description = "Matrícula do usuário", required = true) @PathVariable String registrationNumber,
            @Valid @RequestBody UserDTO.Update request
    );

    @Operation(summary = "Atualizar status do usuário", description = "Atualiza o status de um usuário existente, os valores aceitos são ACTIVE ou INACTIVE")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status do usuário atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = UserDTO.Response.class))),
            @ApiResponse(responseCode = "404", description = "Status do usuário atualizado não encontrado")
    })
    @PatchMapping("/{registrationNumber}/status")
    ResponseEntity<UserDTO.Response> updateStatus(
            @Parameter(description = "Matrícula do usuário", required = true) @PathVariable String registrationNumber,
            @RequestBody UserDTO.UpdateStatus request
    );

    @Operation(summary = "Reenviar e-mail de cadastro", description = "Reenvia o e-mail com link mágico para o usuário definir sua senha")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "E-mail reenviado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @PostMapping("/{registrationNumber}/send-registration-email")
    ResponseEntity<Void> sendRegistrationEmail(
            @Parameter(description = "Matrícula do usuário", required = true) @PathVariable String registrationNumber
    );

    @Operation(
            summary = "Listar departamentos com usuários alocados",
            description = "Retorna apenas os departamentos que possuem ao menos um usuário com alocação ativa na data atual (job assignment vigente)"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de departamentos retornada com sucesso",
                    content = @Content(schema = @Schema(implementation = DepartmentDTO.class))),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    @GetMapping("hasAnyAuthority('ADMIN')")
    @PatchMapping("/departments")
    ResponseEntity<List<DepartmentDTO>> getDepartmentsWithUsers();
}
