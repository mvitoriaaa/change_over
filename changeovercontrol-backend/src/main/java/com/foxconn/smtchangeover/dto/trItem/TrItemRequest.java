package com.foxconn.smtchangeover.dto.trItem;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TrItemRequest {
    @NotBlank(message = "Part Number is required")
    @Schema(description = "Número do TR", example = "tr-001")
    private String trNumber;

    @NotBlank(message = "Work Order SAP number is required")
    @Schema(description = "Número da Work Order no SAP", example = "woSAP-001")
    private String woSapNumber;
}
