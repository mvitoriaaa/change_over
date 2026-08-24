package com.foxconn.smtchangeover.dto.assembly;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssemblyPauseRquestDTO {
    @NotNull
    @Schema(description = "AssemblyId", example = "1")
    private Long assemblyId;

    @NotBlank
    @Schema(description = "Motivo para a pausa", example = "Ginástica laboral")
    private String justification;
}