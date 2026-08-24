package com.foxconn.smtchangeover.event.emit.checkList;

import com.foxconn.smtchangeover.dto.checklist.DepartmentSummaryDTO;
import com.foxconn.smtchangeover.dto.checklist.WebsocketUpdateTaskChecklistDTO;

import java.util.List;

public record ChecklistOperationResultUpdateEvent(WebsocketUpdateTaskChecklistDTO checklistOperationResult, Long checklistOperationId, List<DepartmentSummaryDTO> departmentSummary
) {
}
