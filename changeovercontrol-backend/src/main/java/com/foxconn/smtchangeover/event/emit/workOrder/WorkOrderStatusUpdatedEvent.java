package com.foxconn.smtchangeover.event.emit.workOrder;

import com.foxconn.smtchangeover.enums.Status;

public record WorkOrderStatusUpdatedEvent(Long workOrderId, Status oldStatus, Status newStatus) {
}
