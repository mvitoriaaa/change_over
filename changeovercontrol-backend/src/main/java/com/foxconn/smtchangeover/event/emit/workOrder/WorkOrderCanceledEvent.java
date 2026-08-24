package com.foxconn.smtchangeover.event.emit.workOrder;

import com.foxconn.smtchangeover.model.WorkOrder;

public record WorkOrderCanceledEvent(WorkOrder workOrder) {
}
