package com.foxconn.smtchangeover.event.emit.assembly;

public record AssemblyCreatedRequestEvent(Long workOrderId, Double percentage) {
}