package com.foxconn.smtchangeover.dto.assembly;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssemblyFinishRequestDTO {

    @NotNull(message = "Assembly ID is required")
    private Long assemblyId;

    @NotNull(message = "Finished by is required")
    private String finishedBy;

    private String justification;

    @NotNull(message = "Double Check Percentage is required")
    @Min(value = 0, message = "Percentage must be between 0 and 100")
    @Max(value = 100, message = "Percentage must be between 0 and 100")
    private Integer doubleCheckPercentage;
}