package com.foxconn.smtchangeover.event.emit.tr;

public record TrDeliveryUpdatedEvent(
        Long workOrderId,
        int newDeliveryPercentage
) {
}