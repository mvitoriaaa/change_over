package com.foxconn.smtchangeover.alert.channel;

import lombok.Builder;

import java.util.List;

/**
 * Dados necessários para despachar um alerta via qualquer canal.
 */
@Builder
public record AlertPayload(
        Long checklistOperationId,
        String smtLineName,
        String partNumber,
        String whatsappGroupId,
        Long flowId,
        String message,
        int templateNumber,
        List<Integer> delayedItemNumbers,
        Long overallDelayMinutes
) {}
