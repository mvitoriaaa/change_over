package com.foxconn.smtchangeover.event.emit.workOrder;

public record WorkOrderPriorityUpdatedEvent(Long workOrderId, Integer oldPriority, Integer newPriority) {
}
