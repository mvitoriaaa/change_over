package com.foxconn.smtchangeover.event.emit.checkList;

import com.foxconn.smtchangeover.dto.checklist.WebsocketCreateTaskChecklistReportDTO;

public record ChecklistOperationResultReportCreateEvent(
        WebsocketCreateTaskChecklistReportDTO checklistOperationResultReport, Long checklistOperationId) {
}
