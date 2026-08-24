package com.foxconn.smtchangeover.dto.checklist;

import com.foxconn.smtchangeover.enums.ChecklistOperationType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChecklistOperationStartRequestDTO {

    @NotNull(message = "checklistId is required")
    private Long checklistId;

    private Long flowId;

    @NotNull(message = "type is required")
    private ChecklistOperationType type;
}