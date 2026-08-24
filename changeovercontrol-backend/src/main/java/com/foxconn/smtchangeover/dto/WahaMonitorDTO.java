package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.ChecklistAlertQueueStatus;
import com.foxconn.smtchangeover.enums.ChecklistAlertSendStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class WahaMonitorDTO {

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(name = "WahaMonitorStats")
    public static class Stats {
        private long dailySentCount;
        private int dailySendLimit;
        private long pendingQueueCount;
        private boolean dailyLimitReached;
        /** Circuit breaker aberto por suspensão diária (≥ suspension-threshold msgs). */
        private boolean circuitBreakerOpen;
        /** Horário em que o circuit breaker foi aberto; null quando fechado. */
        private java.time.LocalDateTime circuitBreakerOpenedAt;
        /** Threshold de envio de e-mail de alerta (configurável). */
        private int alertThreshold;
        /** Threshold de suspensão do canal WhatsApp (configurável). */
        private int suspensionThreshold;
        /** Limite máximo de mensagens por hora (configurável). */
        private int maxPerHour;
        /** Mensagens enviadas na hora atual. */
        private long hourlySentCount;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(name = "WahaAlertLog")
    public static class AlertLog {
        private Long id;
        private Long checklistOperationId;
        private String smtLineName;
        private String partNumber;
        private String whatsappGroupId;
        private String message;
        private Integer templateNumber;
        private String delayedItemNumbers;
        private Long overallDelayMinutes;
        private ChecklistAlertSendStatus status;
        private LocalDateTime sentAt;
        private String errorMessage;
        private Long flowId;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(name = "WahaAlertQueue")
    public static class AlertQueue {
        private Long id;
        private Long checklistOperationId;
        private LocalDateTime scheduledSendAt;
        private ChecklistAlertQueueStatus status;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(name = "WahaHourlyStat")
    public static class HourlyStat {
        private int hour;
        private long count;
    }
}
