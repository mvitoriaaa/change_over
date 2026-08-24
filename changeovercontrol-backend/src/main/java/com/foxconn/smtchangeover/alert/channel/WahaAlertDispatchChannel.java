package com.foxconn.smtchangeover.alert.channel;

import com.foxconn.smtchangeover.enums.ChecklistAlertSendStatus;
import com.foxconn.smtchangeover.model.ChecklistAlertSendLog;
import com.foxconn.smtchangeover.service.WahaCircuitBreakerService;
import com.foxconn.smtchangeover.service.WahaHealthMonitorService;
import com.foxconn.smtchangeover.service.WhatsAppNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class WahaAlertDispatchChannel implements AlertDispatchChannel {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final WhatsAppNotificationService whatsAppNotificationService;
    private final WahaCircuitBreakerService circuitBreaker;
    private final WahaHealthMonitorService wahaHealthMonitor;

    @Value("${app.waha.enabled:true}")
    private boolean wahaEnabled;

    @Override
    public boolean isApplicable(AlertPayload payload) {
        return payload.whatsappGroupId() != null && !payload.whatsappGroupId().isBlank();
    }

    @Override
    public ChecklistAlertSendLog dispatch(AlertPayload payload) {
        ChecklistAlertSendLog.ChecklistAlertSendLogBuilder logBuilder = ChecklistAlertSendLog.builder()
                .checklistOperationId(payload.checklistOperationId())
                .smtLineName(payload.smtLineName())
                .partNumber(payload.partNumber())
                .whatsappGroupId(payload.whatsappGroupId())
                .flowId(payload.flowId())
                .message(payload.message())
                .templateNumber(payload.templateNumber())
                .delayedItemNumbers(formatItemNumbers(payload))
                .overallDelayMinutes(payload.overallDelayMinutes())
                .sentAt(LocalDateTime.now(MANAUS_ZONE));

        if (!wahaEnabled) {
            log.info("[WahaAlert] DISABLED — mensagem não enviada (app.waha.enabled=false) | operationId={}",
                    payload.checklistOperationId());
            return logBuilder.status(ChecklistAlertSendStatus.SENT).build();
        }

        if (wahaHealthMonitor.isDown()) {
            log.info("[WahaAlert] SKIPPED — canal WAHA indisponível (health monitor) | operationId={}",
                    payload.checklistOperationId());
            return logBuilder.status(ChecklistAlertSendStatus.SKIPPED)
                    .errorMessage("WAHA_HEALTH_DOWN — canal indisponível por falhas de conectividade")
                    .build();
        }

        if (circuitBreaker.isSuspended()) {
            log.info("[WahaAlert] SKIPPED — circuit breaker aberto (suspensão diária) | operationId={}",
                    payload.checklistOperationId());
            return logBuilder.status(ChecklistAlertSendStatus.SKIPPED)
                    .errorMessage("Suspenso por " + circuitBreaker.getSuspensionThreshold() + "+ msgs/dia — aguardando reabertura")
                    .build();
        }

        if (circuitBreaker.isHourlyLimitReached()) {
            log.info("[WahaAlert] SKIPPED — limite horário atingido ({} msgs/h) | operationId={}",
                    circuitBreaker.getMaxPerHour(), payload.checklistOperationId());
            return logBuilder.status(ChecklistAlertSendStatus.SKIPPED)
                    .errorMessage("Limite de " + circuitBreaker.getMaxPerHour() + " msgs/hora atingido")
                    .build();
        }

        log.info("[WahaAlert] Iniciando envio | operationId={} | groupId={} | template=V{}",
                payload.checklistOperationId(), payload.whatsappGroupId(), payload.templateNumber());
        try {
            whatsAppNotificationService.sendMessageWithWahaFlow(payload.whatsappGroupId(), payload.message());
            log.info("[WahaAlert] Envio concluído com sucesso | operationId={} | groupId={} | template=V{}",
                    payload.checklistOperationId(), payload.whatsappGroupId(), payload.templateNumber());
            return logBuilder.status(ChecklistAlertSendStatus.SENT).build();
        } catch (Exception e) {
            log.error("[WahaAlert] Falha no envio | operationId={} | groupId={} | error={}",
                    payload.checklistOperationId(), payload.whatsappGroupId(), e.getMessage(), e);
            return logBuilder.status(ChecklistAlertSendStatus.FAILED).errorMessage(e.getMessage()).build();
        }
    }

    private String formatItemNumbers(AlertPayload payload) {
        if (payload.delayedItemNumbers() == null || payload.delayedItemNumbers().isEmpty()) return "";
        return payload.delayedItemNumbers().stream()
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }
}
