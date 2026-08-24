package com.foxconn.smtchangeover.dto.resource;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ResourceItemsRequestDTO {

    @NotNull(message = "O ID do recurso é obrigatório.")
    private Long resourceId;

    @NotNull(message = "O ID do checklist itens é obrigatório.")
    private Long checklistItensId;

    @NotNull(message = "A quantidade é obrigatória.")
    @Min(value = 1, message = "A quantidade deve ser pelo menos 1.")
    private Integer quantity;
}
