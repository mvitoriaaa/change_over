package com.foxconn.smtchangeover.event.emit.bom;

import com.foxconn.smtchangeover.model.Bom;

public record BomCreatedEvent(Bom bom, boolean isUpdate) {
}