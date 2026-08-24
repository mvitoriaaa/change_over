package com.foxconn.smtchangeover.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Scheduler de alertas de itens atrasados no Checklist Operation.
 *
 * - detectNewDelays: roda a cada 60 s (initialDelay 30 s); detecta itens atrasados
 *   e agenda entrada na fila.
 * - processDueAlerts: roda a cada 30 s (initialDelay 60 s); despacha entradas vencidas.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistAlertScheduler {

    private final ChecklistAlertService checklistAlertService;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("[ChecklistAlertScheduler] Scheduler registrado — " +
                "detectNewDelays inicia em 30s (ciclo 60s) | " +
                "processDueAlerts inicia em 60s (ciclo 30s)");
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void detectNewDelays() {
        log.info("[ChecklistAlertScheduler] >>> Iniciando detecção de atrasos");
        try {
            checklistAlertService.detectAndScheduleAlerts();
            log.info("[ChecklistAlertScheduler] <<< Detecção concluída");
        } catch (Exception e) {
            log.error("[ChecklistAlertScheduler] Erro na detecção de atrasos | error={}", e.getMessage(), e);
        }
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 60_000)
    public void processDueAlerts() {
        log.info("[ChecklistAlertScheduler] >>> Iniciando despacho da fila");
        try {
            checklistAlertService.processDueAlerts();
            log.info("[ChecklistAlertScheduler] <<< Despacho concluído");
        } catch (Exception e) {
            log.error("[ChecklistAlertScheduler] Erro no despacho da fila | error={}", e.getMessage(), e);
        }
    }
}
