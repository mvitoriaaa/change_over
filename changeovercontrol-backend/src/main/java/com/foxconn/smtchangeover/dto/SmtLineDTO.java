package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "DTO que representa a 'Linha SMT'")
public record SmtLineDTO(
        @Schema(description = "Linha SMT", example = "SMT-01")
        String smtLine
) {
}