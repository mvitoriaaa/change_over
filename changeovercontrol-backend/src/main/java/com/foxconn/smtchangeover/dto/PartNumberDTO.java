package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "DTO que representa o número do 'part number'")
public record PartNumberDTO(
        @Schema(description = "O part number do componente", example = "PN-X100")
        String partNumber
) {
}