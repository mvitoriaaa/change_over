package com.foxconn.smtchangeover.dto.assembly;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssemblyStartRequestDTO {

    @NotNull(message = "Work Order ID is required")
    private Long workOrderId;

    @NotNull(message = "Started by is required")
    private String startedBy;
}