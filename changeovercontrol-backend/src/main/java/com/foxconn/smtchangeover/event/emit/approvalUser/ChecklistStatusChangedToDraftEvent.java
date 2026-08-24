package com.foxconn.smtchangeover.event.emit.approvalUser;

import com.foxconn.smtchangeover.model.Checklist;

public record ChecklistStatusChangedToDraftEvent(Checklist checklist) {
}