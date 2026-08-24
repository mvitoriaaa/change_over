package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.PasswordDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = SwaggerConfig.TAG_PASSWORD, description = "Gerenciamento de senhas e links mágicos")
public interface IPasswordController {

    @Operation(summary = "Validar link mágico", description = "Valida o token do link mágico e redireciona para o frontend")
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "Token válido — redireciona para o frontend"),
            @ApiResponse(responseCode = "400", description = "Token inválido, expirado ou já utilizado")
    })
    @GetMapping("/validate/{token}")
    ResponseEntity<Void> validateToken(
            @Parameter(description = "Token do link mágico", required = true) @PathVariable String token
    );

    @Operation(summary = "Definir senha", description = "Define ou redefine a senha do usuário a partir de um token válido (segunda validação do link mágico)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Senha definida com sucesso"),
            @ApiResponse(responseCode = "400", description = "Token inválido, expirado ou já utilizado")
    })
    @PostMapping("/define")
    ResponseEntity<Void> definePassword(@Valid @RequestBody PasswordDTO.DefineRequest request);

    @Operation(summary = "Esqueci a senha", description = "Solicita o envio de e-mail de recuperação de senha")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "E-mail de recuperação enviado (se o usuário existir)")
    })
    @PostMapping("/forgot")
    ResponseEntity<Void> forgotPassword(@Valid @RequestBody PasswordDTO.ForgotRequest request);
}
