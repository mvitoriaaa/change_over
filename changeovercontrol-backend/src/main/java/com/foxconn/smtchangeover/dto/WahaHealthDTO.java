package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

public class WahaHealthDTO {

    @Getter
    @Builder
    @Schema(name = "WahaHealthStatus")
    public static class Status {

        @Schema(description = "true quando o canal WAHA está marcado como indisponível por falhas consecutivas")
        private boolean down;

        @Schema(description = "Número de falhas consecutivas de conectividade acumuladas desde a última verificação bem-sucedida")
        private int consecutiveFailures;

        @Schema(description = "Número de falhas consecutivas necessárias para marcar o canal como indisponível")
        private int failuresThreshold;

        @Schema(description = "Data/hora (Manaus) em que o canal foi marcado como indisponível; null quando saudável")
        private LocalDateTime downSince;

        @Schema(description = "true quando o health check periódico está habilitado (app.waha.health-check.enabled)")
        private boolean healthCheckEnabled;
    }
}
