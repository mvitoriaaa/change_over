package com.foxconn.smtchangeover.dto.checklist;

import lombok.Data;

import java.util.List;

@Data
public class ChecklistOperationResultEscalationDTO {
    private Long checklistOperationId;
    private List<Long> escalatedResultIds;

    public ChecklistOperationResultEscalationDTO(Long checklistOperationId, List<Long> escalatedResultIds) {
        this.checklistOperationId = checklistOperationId;
        this.escalatedResultIds = escalatedResultIds;
    }
}
