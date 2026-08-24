package com.foxconn.smtchangeover.event.emit.assembly;

import com.foxconn.smtchangeover.model.Assembly;

public record AssemblyMaterialUpdatedEvent(Assembly assembly, Integer previousPercentage) {
}