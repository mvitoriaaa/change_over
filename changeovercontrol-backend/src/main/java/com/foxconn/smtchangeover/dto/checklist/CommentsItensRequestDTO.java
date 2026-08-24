package com.foxconn.smtchangeover.dto.checklist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CommentsItensRequestDTO {

    @NotBlank(message = "O comentário é obrigatório.")
    @Size(max = 200, message = "O comentário deve ter no máximo 200 caracteres.")
    private String comment;
}
