package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.ChecklistAlertSendLogRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Gerencia o circuit breaker diário do WAHA e o limite por hora.
 *
 * Regras:
 * - Ao atingir alert-threshold msgs/dia → envia e-mail de alerta aos ADMINs (1x/dia)
 * - Ao atingir suspension-threshold msgs/dia → suspende o canal WAHA por suspension-duration-minutes
 * - Ao atingir max-per-hour msgs na hora corrente → bloqueia temporariamente até a próxima hora
 * - Contador diário zera automaticamente à meia-noite (America/Manaus)
 * - Estado mantido em memória; resetado automaticamente no primeiro acesso do novo dia
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WahaCircuitBreakerService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final DateTimeFormatter FORMATTER_PT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATTER_EN = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

    @Value("${app.waha.alert-threshold:50}")
    @Getter private int alertThreshold;

    @Value("${app.waha.suspension-threshold:80}")
    @Getter private int suspensionThreshold;

    @Value("${app.waha.suspension-duration-minutes:60}")
    private long suspensionDurationMinutes;

    @Value("${app.waha.max-per-hour:6}")
    @Getter private int maxPerHour;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final ChecklistAlertSendLogRepository sendLogRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final WahaMonitorSseService sseService;

    // ── Estado em memória ─────────────────────────────────────────────────────
    private volatile LocalDateTime openedAt = null;
    private volatile boolean alertEmailSent = false;
    private volatile LocalDate lastActivityDate = null;

    // ── API pública ───────────────────────────────────────────────────────────

    /** Retorna true se o canal WAHA deve ser bloqueado por suspensão diária. */
    public synchronized boolean isSuspended() {
        resetIfNewDay();
        if (openedAt == null) return false;

        long minutesOpen = java.time.Duration.between(openedAt, LocalDateTime.now(MANAUS_ZONE)).toMinutes();
        if (minutesOpen >= suspensionDurationMinutes) {
            log.info("[WahaCB] Suspensão expirada após {}min — circuit breaker fechado", minutesOpen);
            openedAt = null;
            sseService.broadcastUpdate();
            return false;
        }
        return true;
    }

    /** Retorna true se o limite de mensagens da hora atual foi atingido. */
    public boolean isHourlyLimitReached() {
        LocalDateTime hourStart = LocalDateTime.now(MANAUS_ZONE).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime hourEnd = hourStart.plusHours(1);
        long count = sendLogRepository.countDailySends(hourStart, hourEnd);
        if (count >= maxPerHour) {
            log.info("[WahaCB] Limite horário atingido: {} msgs na hora atual (máx {})", count, maxPerHour);
            return true;
        }
        return false;
    }

    /** Chamado após cada mensagem WAHA enviada com sucesso. Avalia thresholds. */
    public synchronized void onMessageSent() {
        resetIfNewDay();
        long dailyCount = getDailyCount();

        if (!alertEmailSent && dailyCount >= alertThreshold) {
            alertEmailSent = true;
            sendAlertEmailToAdmins(dailyCount);
        }

        if (openedAt == null && dailyCount >= suspensionThreshold) {
            openedAt = LocalDateTime.now(MANAUS_ZONE);
            log.warn("[WahaCB] Circuit breaker ABERTO — {} mensagens hoje (limite de suspensão: {})",
                    dailyCount, suspensionThreshold);
            sseService.broadcastUpdate();
        }
    }

    public synchronized LocalDateTime getOpenedAt() {
        resetIfNewDay();
        return openedAt;
    }

    // ── Interno ───────────────────────────────────────────────────────────────

    private void resetIfNewDay() {
        LocalDate today = LocalDate.now(MANAUS_ZONE);
        if (lastActivityDate != null && !lastActivityDate.equals(today)) {
            log.info("[WahaCB] Novo dia — resetando circuit breaker e flag de alerta");
            openedAt = null;
            alertEmailSent = false;
        }
        lastActivityDate = today;
    }

    private long getDailyCount() {
        LocalDate today = LocalDate.now(MANAUS_ZONE);
        return sendLogRepository.countDailySends(
                today.atStartOfDay(MANAUS_ZONE).toLocalDateTime(),
                today.plusDays(1).atStartOfDay(MANAUS_ZONE).toLocalDateTime());
    }

    private void sendAlertEmailToAdmins(long dailyCount) {
        List<User> admins = userRepository.findAllAdminUsers();
        if (admins.isEmpty()) {
            log.warn("[WahaCB] Nenhum usuário ADMIN encontrado para enviar alerta");
            return;
        }

        String emailSubject = emailSubjectPrefix + " - [Alerta WAHA] Limite de mensagens atingido — " + dailyCount + " msgs enviadas hoje";
        LocalDateTime nowDt = LocalDateTime.now(MANAUS_ZONE);
        String nowPt = nowDt.format(FORMATTER_PT);
        String nowEn = nowDt.format(FORMATTER_EN);

        for (User admin : admins) {
            if (admin.getEmployee() == null) continue;
            String email = admin.getEmployee().getCorporateEmail();
            if (email == null || email.isBlank()) continue;
            String fullName = admin.getEmployee().getFullName();
            try {
                MailLangContentDTO ptContent = new MailLangContentDTO(String.format("%s - Alerta de Limite WAHA", emailSubjectPrefix),
                        buildPtAlertBody(dailyCount, nowPt, fullName), null);
                MailLangContentDTO enContent = new MailLangContentDTO(String.format("%s - WAHA Limit Alert", emailSubjectPrefix),
                        buildEnAlertBody(dailyCount, nowEn, fullName), null);
                mailService.sendTemplateEmail(email, emailSubject, ptContent, enContent,
                        Optional.of("[WahaCB] Alerta de limite WAHA"));
                log.info("[WahaCB] Alerta de limite enviado para {}", email);
            } catch (Exception e) {
                log.error("[WahaCB] Falha ao enviar alerta para {}: {}", email, e.getMessage());
            }
        }
    }

    private String buildPtAlertBody(long dailyCount, String timestamp, String fullName) {
        return "<p>Ol&aacute;, <strong>" + fullName + "</strong>!</p>" +
                "<p>O sistema atingiu <strong>" + dailyCount + " mensagens</strong> WhatsApp hoje (" + timestamp + ").</p>" +
                "<p>O canal ser&aacute; suspenso automaticamente por <strong>" + suspensionDurationMinutes +
                " minuto(s)</strong> ao atingir <strong>" + suspensionThreshold + " mensagens</strong>.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Enviadas hoje</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + dailyCount + " mensagens</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Limite de alerta</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + alertThreshold + " mensagens</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Limite de suspens&atilde;o</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + suspensionThreshold + " mensagens</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Hor&aacute;rio (Manaus)</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + timestamp + "</td></tr>" +
                "</table>" +
                "<p>Nenhuma a&ccedil;&atilde;o &eacute; necess&aacute;ria — a suspens&atilde;o &eacute; tempor&aacute;ria e os envios ser&atilde;o retomados automaticamente.</p>";
    }

    private String buildEnAlertBody(long dailyCount, String timestamp, String fullName) {
        return "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>The system has sent <strong>" + dailyCount + " messages</strong> via WhatsApp today (" + timestamp + ").</p>" +
                "<p>The channel will be automatically suspended for <strong>" + suspensionDurationMinutes +
                " minute(s)</strong> upon reaching <strong>" + suspensionThreshold + " messages</strong>.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Sent today</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + dailyCount + " messages</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Alert threshold</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + alertThreshold + " messages</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Suspension threshold</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + suspensionThreshold + " messages</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Timestamp (Manaus)</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + timestamp + "</td></tr>" +
                "</table>" +
                "<p>No action is required — the suspension is temporary and the system will resume automatically.</p>";
    }
}
