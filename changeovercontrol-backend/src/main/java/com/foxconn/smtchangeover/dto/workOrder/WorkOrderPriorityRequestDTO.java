package com.foxconn.smtchangeover.dto.workOrder;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderPriorityRequestDTO {
    @JsonProperty("id")
    @NotNull(message = "Work Order id is required")
    private Long id;


    @JsonProperty("priority")
    @NotNull(message = "Priority is required")
    @Min(value = 0, message = "Priority must be greater than or equal to 0")
    @Max(value = 9, message = "Priority must be less than or equal to 9")
    private Integer priority;

    @JsonProperty("inCascade")
    @NotNull(message = "In cascade is required")
    private Boolean isInCascade;
}