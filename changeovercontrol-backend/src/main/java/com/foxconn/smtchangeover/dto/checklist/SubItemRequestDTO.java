package com.foxconn.smtchangeover.dto.checklist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubItemRequestDTO {
    @NotNull
    private Long checklistItemId;

    @NotBlank(message = "A descrição do SubItem é obrigatória.")
    private String description;
}