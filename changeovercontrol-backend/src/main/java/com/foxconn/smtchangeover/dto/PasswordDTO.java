package com.foxconn.smtchangeover.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class PasswordDTO {

    @Data
    public static class DefineRequest {
        @NotBlank(message = "Token é obrigatório")
        private String token;

        @NotBlank(message = "Senha é obrigatória")
        @Size(min = 6, max = 12, message = "A senha deve ter entre 6 e 12 caracteres")
        private String password;
    }

    @Data
    public static class ForgotRequest {
        @NotBlank(message = "Matrícula é obrigatória")
        private String registrationNumber;
    }
}
