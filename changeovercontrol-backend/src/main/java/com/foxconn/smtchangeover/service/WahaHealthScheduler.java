package com.foxconn.smtchangeover.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WahaHealthScheduler {

    private final WahaHealthMonitorService healthMonitorService;

    /** Executa verificação imediata ao iniciar a aplicação. */
    @EventListener(ApplicationReadyEvent.class)
    public void checkOnStartup() {
        log.info("[WahaHealthScheduler] Verificação de saúde WAHA no startup");
        healthMonitorService.performHealthCheck();
    }

    /** Verifica conectividade com o WAHA a cada 5 minutos após o startup. */
    @Scheduled(fixedDelay = 300_000)
    public void checkWahaHealth() {
        log.info("[WahaHealthScheduler] Verificação periódica de saúde WAHA");
        healthMonitorService.performHealthCheck();
    }
}
