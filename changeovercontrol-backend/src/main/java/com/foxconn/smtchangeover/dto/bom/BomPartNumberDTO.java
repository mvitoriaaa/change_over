package com.foxconn.smtchangeover.dto.bom;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BomPartNumberDTO {
    @Schema(description = "Número da peça", example = "PART-12345")
    private String partNumber;
}