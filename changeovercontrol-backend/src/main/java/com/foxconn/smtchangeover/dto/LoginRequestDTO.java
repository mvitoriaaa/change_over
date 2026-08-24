package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginRequestDTO {

    @NotBlank(message = "O campo username é obrigatório.")
    @Schema(description = "Username (matrícula) do usuário", example = "abc123")
    private String username;

    @NotBlank(message = "O campo senha é obrigatório.")
    @Schema(description = "Senha do usuário", example = "xxxxxx")
    private String password;
}
