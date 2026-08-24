package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.model.NotificationRecipient;
import com.foxconn.smtchangeover.repository.ChecklistRepository;
import com.foxconn.smtchangeover.repository.NotificationRecipientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationSchedulerService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final NotificationRecipientRepository recipientRepository;
    private final NotificationService notificationService;
    private final ChecklistRepository checklistRepository;

    /**
     * Self-reference via proxy to ensure @Transactional is applied when
     * processRetriesOnStartup delegates to processRetries() at startup.
     * Without this, the direct this.processRetries() call bypasses Spring AOP.
     */
    @Lazy
    @Autowired
    private NotificationSchedulerService self;

    /**
     * Runs on application startup to catch any retries missed while the system was down.
     * Uses the same logic as the scheduled job — only processes recipients whose nextRetryAt has already passed.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void processRetriesOnStartup() {
        log.info("[SCHEDULER] Startup retry check started");
        self.processRetries();
    }

    /**
     * Runs every 60 minutes.
     * Finds SENT recipients whose nextRetryAt has passed and re-sends if appropriate.
     */
    @Scheduled(cron = "0 0 * * * *", zone = "America/Manaus")
//    @Scheduled(cron = "0 */1 * * * *", zone = "America/Manaus") // only for test
    @Transactional
    public void processRetries() {
        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE).plusMinutes(5);
        log.info("[SCHEDULER] Retry job started | now={}", now);

        List<NotificationRecipient> candidates = recipientRepository
                .findPendingRetries(NotificationRecipientStatus.SENT, now);

        if (candidates.isEmpty()) {
            log.info("[SCHEDULER] No pending retries found");
            return;
        }

        log.info("[SCHEDULER] Found {} retry candidate(s)", candidates.size());

        int succeeded = 0, cancelled = 0, failed = 0;
        for (NotificationRecipient recipient : candidates) {
            try {
                boolean wasCancelled = processRecipientRetry(recipient);
                if (wasCancelled) cancelled++;
                else succeeded++;
            } catch (Exception e) {
                failed++;
                log.error("[SCHEDULER] Error processing retry | recipientId={} employee={} error={}",
                        recipient.getId(),
                        recipient.getEmployee() != null ? recipient.getEmployee().getRegistrationNumber() : "unknown",
                        e.getMessage(), e);
            }
        }

        log.info("[SCHEDULER] Retry job finished | sent={} cancelled={} failed={}", succeeded, cancelled, failed);
    }

    /**
     * @return true if the recipient was cancelled (shouldRetry=false), false if a retry was sent
     */
    private boolean processRecipientRetry(NotificationRecipient recipient) {
        if (!shouldRetry(recipient)) {
            log.info("[SCHEDULER] Retry cancelled | recipientId={} employee={} reason=checklist no longer pending",
                    recipient.getId(), recipient.getEmployee().getRegistrationNumber());
            recipient.setStatus(NotificationRecipientStatus.CANCELLED);
            recipient.setNextRetryAt(null);
            recipientRepository.save(recipient);
            return true;
        }

        List<NotificationChannel> channels =
                notificationService.resolveChannelsFromDeliveries(recipient.getId());

        if (channels.isEmpty()) {
            channels = List.of(NotificationChannel.EMAIL);
        }

        log.info("[SCHEDULER] Sending retry | recipientId={} employee={} channels={} retryCount={}",
                recipient.getId(),
                recipient.getEmployee().getRegistrationNumber(),
                channels,
                recipient.getRetryCount());
        notificationService.sendToRecipient(recipient, recipient.getNotification(), channels);
        return false;
    }

    /**
     * Decides whether a pending notification should be retried for the given recipient.
     *
     * <p>Rules:
     * <ul>
     *   <li>APPROVAL_FLOW context → retry only while the linked checklist is still PENDING.</li>
     *   <li>Any other context → always retry (default behaviour).</li>
     * </ul>
     *
     * @param recipient the recipient being evaluated
     * @return {@code true} to proceed; {@code false} to cancel further retries
     */
    protected boolean shouldRetry(NotificationRecipient recipient) {
        NotificationContextType contextType = recipient.getNotification().getContextType();
        Long contextId = recipient.getNotification().getContextId();

        if (contextType == NotificationContextType.CHECKLIST && contextId != null) {
            return checklistRepository.findById(contextId)
                    .map(c -> ChecklistAprovStatus.PENDING == c.getStatus())
                    .orElse(false);
        }

        return true;
    }
}