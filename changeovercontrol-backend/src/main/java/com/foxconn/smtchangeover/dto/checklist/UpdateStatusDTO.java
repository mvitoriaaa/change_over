package com.foxconn.smtchangeover.dto.checklist;

import com.foxconn.smtchangeover.enums.ChecklistStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStatusDTO {
    @NotNull(message = "Status cannot be null")
    private ChecklistStatus status;
}
