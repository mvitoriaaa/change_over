package com.foxconn.smtchangeover.dto.trItem;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TrItemDeliveryRequest {
    @JsonProperty("id")
    @NotNull(message = "Tr id is required")
    @Schema(description = "ID do registro", example = "1")
    private Long id;

    @JsonProperty("deliveryPercentage")
    @NotNull(message = "A percentage of the material delivered is required")
    @Schema(description = "Porcentagem do material entregue", example = "27%")
    private int deliveryPercentage;

    @JsonProperty("justification")
    @NotBlank(message = "A justification is required for the delivery.")
    @Schema(description = "Justificativa da entrega", example = "Material entregue para inicio da montagem")
    private String justification;
}