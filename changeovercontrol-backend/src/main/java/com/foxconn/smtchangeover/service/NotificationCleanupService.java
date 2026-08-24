package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.NotificationCleanupStatus;
import com.foxconn.smtchangeover.model.NotificationCleanupLog;
import com.foxconn.smtchangeover.repository.NotificationCleanupLogRepository;
import com.foxconn.smtchangeover.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Rotina de retenção de notificações.
 *
 * Remove periodicamente notificações antigas para manter a base enxuta:
 * - Elegíveis: criadas há mais de {@code app.notification.cleanup.retention-days}
 *   dias (padrão 90) e com todos os recipients lidos.
 * - Notificações com qualquer recipient não lido nunca são removidas por esta regra.
 * - A remoção apaga o registro por completo (recipients, mensagens em todos os
 *   idiomas, deliveries e action links).
 *
 * Configuração interna (sem interface para o usuário), em application.properties:
 * retention-days, cron e batch-size.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationCleanupService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final NotificationRepository notificationRepository;
    private final NotificationCleanupLogRepository cleanupLogRepository;

    /**
     * Self-reference via proxy to ensure @Transactional is applied per batch when
     * called from the scheduled loop (mirrors NotificationSchedulerService pattern).
     */
    @Lazy
    @Autowired
    private NotificationCleanupService self;

    @Value("${app.notification.cleanup.retention-days:90}")
    private int retentionDays;

    @Value("${app.notification.cleanup.batch-size:500}")
    private int batchSize;

    /**
     * Executa a limpeza também no startup da aplicação, para cobrir execuções
     * agendadas perdidas enquanto o sistema estava fora do ar (mesmo padrão do
     * NotificationSchedulerService.processRetriesOnStartup).
     */
    @EventListener(ApplicationReadyEvent.class)
    public void cleanupOnStartup() {
        log.info("[NOTIFICATION CLEANUP] Startup cleanup started");
        cleanupExpiredNotifications();
    }

    @Scheduled(cron = "${app.notification.cleanup.cron:0 0 3 * * *}", zone = "America/Manaus")
    public void cleanupExpiredNotifications() {
        LocalDateTime executedAt = LocalDateTime.now(MANAUS_ZONE);
        LocalDateTime cutoff = executedAt.minusDays(retentionDays);
        int totalRemoved = 0;

        try {
            log.info("[NOTIFICATION CLEANUP] Job started | retentionDays={} | cutoff={} | batchSize={}",
                    retentionDays, cutoff, batchSize);

            int removedInBatch;
            do {
                removedInBatch = self.deleteNextBatch(cutoff);
                totalRemoved += removedInBatch;
            } while (removedInBatch == batchSize);

            log.info("[NOTIFICATION CLEANUP] Job finished | notificationsRemoved={}", totalRemoved);
            saveExecutionLog(executedAt, cutoff, totalRemoved, NotificationCleanupStatus.SUCCESS, null);
        } catch (Exception e) {
            log.error("[NOTIFICATION CLEANUP] Job failed", e);
            saveExecutionLog(executedAt, cutoff, totalRemoved, NotificationCleanupStatus.FAILED, e.getMessage());
        }
    }

    /**
     * Persiste o resultado da execução para rastreabilidade consultável
     * (endpoint de listagem restrito ao super admin). Falha ao gravar o log
     * não pode derrubar a rotina — apenas registra no log da aplicação.
     */
    private void saveExecutionLog(LocalDateTime executedAt, LocalDateTime cutoff, int totalRemoved,
                                  NotificationCleanupStatus status, String errorMessage) {
        try {
            cleanupLogRepository.save(NotificationCleanupLog.builder()
                    .executedAt(executedAt)
                    .cutoffDate(cutoff)
                    .retentionDays(retentionDays)
                    .batchSize(batchSize)
                    .removedCount(totalRemoved)
                    .status(status)
                    .errorMessage(errorMessage)
                    .build());
        } catch (Exception e) {
            log.error("[NOTIFICATION CLEANUP] Failed to persist execution log", e);
        }
    }

    /**
     * Remove um lote de notificações elegíveis em transação própria (curta),
     * para não segurar locks longos nem degradar o uso normal do sistema.
     * Filhos são removidos antes do pai para respeitar as FKs:
     * action links / deliveries / mensagens → recipients → recipient groups → notification.
     *
     * @return quantidade de notificações removidas neste lote
     */
    @Transactional
    public int deleteNextBatch(LocalDateTime cutoff) {
        List<Long> notificationIds = notificationRepository
                .findExpiredReadNotificationIds(cutoff, PageRequest.of(0, batchSize));

        if (notificationIds.isEmpty()) {
            log.info("[NOTIFICATION CLEANUP] No eligible notifications identified for removal");
            return 0;
        }

        log.info("[NOTIFICATION CLEANUP] Eligible notifications identified for removal | count={}", notificationIds.size());

        notificationRepository.deleteActionLinksByNotificationIds(notificationIds);
        notificationRepository.deleteDeliveriesByNotificationIds(notificationIds);
        notificationRepository.deleteRecipientMessagesByNotificationIds(notificationIds);
        notificationRepository.deleteRecipientsByNotificationIds(notificationIds);
        notificationRepository.deleteRecipientGroupsByNotificationIds(notificationIds);
        int removed = notificationRepository.deleteNotificationsByIds(notificationIds);

        log.info("[NOTIFICATION CLEANUP] Batch removed | count={}", removed);
        return removed;
    }
}
