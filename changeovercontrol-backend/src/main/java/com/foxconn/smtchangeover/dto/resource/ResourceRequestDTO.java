package com.foxconn.smtchangeover.dto.resource;
import com.foxconn.smtchangeover.enums.ResourceCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResourceRequestDTO {

    @NotBlank(message = "A descrição não pode ser vazia.")
    @Size(max = 50, message = "A descrição pode ter no máximo 50 caracteres.")
    private String description;

    @NotNull(message = "A categoria não pode ser vazia.")
    private ResourceCategory category;

}
