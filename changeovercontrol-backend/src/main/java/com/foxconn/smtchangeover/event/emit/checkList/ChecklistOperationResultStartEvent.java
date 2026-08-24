package com.foxconn.smtchangeover.event.emit.checkList;

import com.foxconn.smtchangeover.dto.checklist.WebsocketStartTaskChecklistDTO;

public record ChecklistOperationResultStartEvent(WebsocketStartTaskChecklistDTO result, Long checklistOperationId) {
}
