package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.UserRepository;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.EOFException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Verifica periodicamente se o canal WAHA está acessível.
 * Após {@code failuresThreshold} falhas consecutivas, marca o canal como indisponível
 * e notifica os ADMINs por e-mail. Ao recuperar, envia e-mail de recuperação.
 *
 * Distinção em relação ao {@link WahaCircuitBreakerService}:
 * - CircuitBreaker → baseado em VOLUME (limite diário/horário de mensagens enviadas)
 * - HealthMonitor  → baseado em CONECTIVIDADE (servidor WAHA acessível ou não)
 *
 * Quando o CircuitBreaker suspende o canal, o HealthMonitor pula a verificação
 * para não contar falhas de conectividade causadas por suspensão proposital.
 */
@Slf4j
@Service
public class WahaHealthMonitorService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final DateTimeFormatter FORMATTER_PT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATTER_EN = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");
    private static final String HEALTH_PATH = "/ping";

    @Value("${app.waha.healthcheck.enabled:false}")
    @Getter
    private boolean enabled;

    @Value("${app.waha.health-check.consecutive-failures-threshold:1}")
    @Getter
    private int failuresThreshold;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final RestTemplate restTemplate;

    @Value("${waha.base-url}")
    @Getter
    private String baseUrl;

    @Value("${waha.api-key}")
    @Getter
    private String apiKey;

    private final UserRepository userRepository;
    private final MailService mailService;

    /**
     * Intervalo mínimo entre chamadas reais ao WAHA, independente de quantas vezes
     * {@link #performHealthCheck()} for invocado (scheduler, restarts sucessivos do app, etc.).
     * Protege contra o rate limit do próprio WhatsApp para {@code groupFetchAllParticipating},
     * que é a operação por trás de {@link #HEALTH_PATH}.
     */
    private static final long MIN_CHECK_INTERVAL_MILLIS = 240_000; // 4 min

    // ── In-memory state ───────────────────────────────────────────────────────
    @Getter private volatile int consecutiveFailures = 0;
    @Getter private volatile boolean down = false;
    @Getter private volatile LocalDateTime downSince = null;
    private volatile long lastCheckAttemptMillis = 0;

    public WahaHealthMonitorService(RestTemplate restTemplate,
                                    UserRepository userRepository,
                                    MailService mailService) {
        this.restTemplate = restTemplate;
        this.userRepository = userRepository;
        this.mailService = mailService;
    }

    /**
     * Realiza a verificação de saúde. Chamado pelo scheduler a cada 5 minutos (e uma vez no startup).
     * Pula silenciosamente se o health check estiver desabilitado.
     * Também pula (sem chamar o WAHA) se a última tentativa real ocorreu há menos de
     * {@link #MIN_CHECK_INTERVAL_MILLIS} — proteção contra chamadas repetidas em pouco tempo
     * (ex.: reinícios sucessivos da aplicação disparando {@code ApplicationReadyEvent} várias vezes).
     * Suspensão do CircuitBreaker de volume NÃO interrompe a verificação —
     * volume alto não implica inacessibilidade do servidor.
     */
    public synchronized void performHealthCheck() {
        if (!enabled) {
            log.info("[WahaHealth] Verificação desabilitada (app.waha.health-check.enabled=false)");
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastCheckAttemptMillis < MIN_CHECK_INTERVAL_MILLIS) {
            log.debug("[WahaHealth] Verificação pulada — última tentativa há menos de {}ms", MIN_CHECK_INTERVAL_MILLIS);
            return;
        }
        lastCheckAttemptMillis = now;

        boolean healthy = checkConnectivity();

        if (healthy) {
            handleSuccess();
        } else {
            handleFailure();
        }
    }

    private void handleSuccess() {
        if (down) {
            LocalDateTime wasDownSince = downSince;
            down = false;
            downSince = null;
            consecutiveFailures = 0;
            log.info("[WahaHealth] RECOVERED — canal WAHA restaurado | wasDownSince={}", wasDownSince);
            sendRecoveryEmailToAdmins(wasDownSince);
        } else {
            if (consecutiveFailures > 0) {
                log.info("[WahaHealth] OK — falhas consecutivas resetadas ({} → 0)", consecutiveFailures);
            } else {
                log.info("[WahaHealth] OK");
            }
            consecutiveFailures = 0;
        }
    }

    private void handleFailure() {
        consecutiveFailures++;
        log.warn("[WahaHealth] FALHA na verificação de conectividade | consecutiveFailures={}/{}", consecutiveFailures, failuresThreshold);

        if (!down && consecutiveFailures >= failuresThreshold) {
            down = true;
            downSince = LocalDateTime.now(MANAUS_ZONE);
            log.error("[WahaHealth] WAHA INDISPONÍVEL — {} falhas consecutivas | downSince={}", consecutiveFailures, downSince);
            sendDownAlertToAdmins();
        }
    }

    /**
     * Verifica conectividade chamando {@link #HEALTH_PATH}. Usa a rota de contagem de grupos
     * (mais leve que {@code /api/default/groups}) em vez de {@code /health} porque este ambiente
     * não expõe {@code /health}. Como essa rota ainda passa por {@code groupFetchAllParticipating}
     * do Baileys — a mesma operação usada por {@code WhatsAppNotificationService.getGroups} e sujeita
     * ao rate limit do próprio WhatsApp ("rate-overlimit") — o intervalo do scheduler
     * ({@link WahaHealthScheduler}) deve ser mantido baixo o suficiente para não somar com o uso
     * real da listagem de grupos do frontend.
     */
    private boolean checkConnectivity() {
        String url = baseUrl + HEALTH_PATH;

        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
                log.info("[WahaHealth] Status={} | Body={}", response.getStatusCode(), response.getBody());
                return response.getStatusCode().is2xxSuccessful();
            } catch (Exception e) {
                if (attempt == 1 && isStaleConnectionError(e)) {
                    // Conexão keep-alive pooled já fechada pelo servidor (idle timeout do WAHA) —
                    // a próxima tentativa abre um socket novo. Ver comentário em SmtChangeoverApplication.main.
                    log.warn("[WahaHealth] Conexão pooled stale, tentando novamente com socket novo | url={}", url);
                    continue;
                }
                log.warn("[WahaHealth] Falha de conectividade | url={} | error={}", url, e.getMessage(), e);
                return false;
            }
        }
        return false;
    }

    private boolean isStaleConnectionError(Exception e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof EOFException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private void sendDownAlertToAdmins() {
        List<User> admins = userRepository.findAllAdminUsers();
        if (admins.isEmpty()) {
            log.warn("[WahaHealth] Nenhum ADMIN encontrado para enviar alerta de indisponibilidade");
            return;
        }

        String subject = emailSubjectPrefix + " - [Alerta WAHA] Canal WhatsApp indisponível";
        String nowPt = downSince.format(FORMATTER_PT);
        String nowEn = downSince.format(FORMATTER_EN);

        for (User admin : admins) {
            if (admin.getEmployee() == null) continue;
            String email = admin.getEmployee().getCorporateEmail();
            String fullName = admin.getEmployee().getFullName();
            if (email == null || email.isBlank()) continue;
            try {
                MailLangContentDTO ptContent = new MailLangContentDTO(subject, buildDownBodyPt(fullName, nowPt), null);
                MailLangContentDTO enContent = new MailLangContentDTO(
                        String.format("%s - [WAHA Alert] WhatsApp channel unavailable", emailSubjectPrefix),
                        buildDownBodyEn(fullName, nowEn), null);
                mailService.sendTemplateEmail(email, subject, ptContent, enContent,
                        Optional.of("[WahaHealth] Alerta de indisponibilidade WAHA"));
                log.info("[WahaHealth] Alerta de indisponibilidade enviado para {}", email);
            } catch (Exception e) {
                log.error("[WahaHealth] Falha ao enviar alerta para {}: {}", email, e.getMessage());
            }
        }
    }

    private void sendRecoveryEmailToAdmins(LocalDateTime wasDownSince) {
        List<User> admins = userRepository.findAllAdminUsers();
        if (admins.isEmpty()) return;

        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE);
        String subject = emailSubjectPrefix + " - [WAHA] Canal WhatsApp restaurado";
        String nowPt = now.format(FORMATTER_PT);
        String nowEn = now.format(FORMATTER_EN);
        String downSincePt = wasDownSince != null ? wasDownSince.format(FORMATTER_PT) : "-";
        String downSinceEn = wasDownSince != null ? wasDownSince.format(FORMATTER_EN) : "-";

        for (User admin : admins) {
            if (admin.getEmployee() == null) continue;
            String email = admin.getEmployee().getCorporateEmail();
            String fullName = admin.getEmployee().getFullName();
            if (email == null || email.isBlank()) continue;
            try {
                MailLangContentDTO ptContent = new MailLangContentDTO(subject,
                        buildRecoveryBodyPt(fullName, nowPt, downSincePt), null);
                MailLangContentDTO enContent = new MailLangContentDTO(
                        String.format("%s - [WAHA] WhatsApp channel restored", emailSubjectPrefix),
                        buildRecoveryBodyEn(fullName, nowEn, downSinceEn), null);
                mailService.sendTemplateEmail(email, subject, ptContent, enContent,
                        Optional.of("[WahaHealth] Recuperação do canal WAHA"));
                log.info("[WahaHealth] E-mail de recuperação enviado para {}", email);
            } catch (Exception e) {
                log.error("[WahaHealth] Falha ao enviar e-mail de recuperação para {}: {}", email, e.getMessage());
            }
        }
    }

    // ── Email body builders ───────────────────────────────────────────────────

    private String buildDownBodyPt(String fullName, String timestamp) {
        return "<p>Ol&aacute;, <strong>" + fullName + "</strong>!</p>" +
                "<p>O sistema detectou que o canal de mensageria <strong>WhatsApp (WAHA)</strong> est&aacute; " +
                "<strong style=\"color:#d32f2f;\">indispon&iacute;vel</strong> desde <strong>" + timestamp + "</strong>.</p>" +
                "<p>Ap&oacute;s <strong>" + failuresThreshold + " verifica&ccedil;&otilde;es consecutivas com falha</strong>, " +
                "o sistema passou a utilizar apenas <strong>e-mail</strong> como canal de escalada autom&aacute;tica.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Status do canal</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0; color: #d32f2f;\"><strong>INDISPON&Iacute;VEL</strong></td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Indispon&iacute;vel desde</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + timestamp + "</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Falhas consecutivas</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + failuresThreshold + "</td></tr>" +
                "</table>" +
                "<p>Quando o canal for restaurado, voc&ecirc; receber&aacute; um novo e-mail de confirma&ccedil;&atilde;o.</p>" +
                "<p>Verifique o servidor WAHA e consulte o monitor em <strong>Change Over Control → Monitor WAHA</strong>.</p>";
    }

    private String buildDownBodyEn(String fullName, String timestamp) {
        return "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>The system detected that the <strong>WhatsApp (WAHA)</strong> messaging channel is " +
                "<strong style=\"color:#d32f2f;\">unavailable</strong> since <strong>" + timestamp + "</strong>.</p>" +
                "<p>After <strong>" + failuresThreshold + " consecutive failed checks</strong>, " +
                "the system has switched to <strong>email only</strong> as the automatic escalation channel.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Channel status</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0; color: #d32f2f;\"><strong>UNAVAILABLE</strong></td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Unavailable since</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + timestamp + "</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Consecutive failures</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + failuresThreshold + "</td></tr>" +
                "</table>" +
                "<p>When the channel is restored, you will receive a confirmation email.</p>" +
                "<p>Please check the WAHA server and consult the monitor at <strong>Change Over Control → WAHA Monitor</strong>.</p>";
    }

    private String buildRecoveryBodyPt(String fullName, String nowPt, String downSincePt) {
        return "<p>Ol&aacute;, <strong>" + fullName + "</strong>!</p>" +
                "<p>O canal de mensageria <strong>WhatsApp (WAHA)</strong> foi " +
                "<strong style=\"color:#388e3c;\">restaurado</strong> em <strong>" + nowPt + "</strong>.</p>" +
                "<p>O sistema voltou a utilizar o WhatsApp como canal de escalada autom&aacute;tica.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Status do canal</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0; color: #388e3c;\"><strong>RESTAURADO</strong></td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Restaurado em</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + nowPt + "</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Per&iacute;odo de indisponibilidade</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">desde " + downSincePt + "</td></tr>" +
                "</table>" +
                "<p>Nenhuma a&ccedil;&atilde;o &eacute; necess&aacute;ria.</p>";
    }

    private String buildRecoveryBodyEn(String fullName, String nowEn, String downSinceEn) {
        return "<p>Hello, <strong>" + fullName + "</strong>!</p>" +
                "<p>The <strong>WhatsApp (WAHA)</strong> messaging channel has been " +
                "<strong style=\"color:#388e3c;\">restored</strong> at <strong>" + nowEn + "</strong>.</p>" +
                "<p>The system has resumed using WhatsApp as the automatic escalation channel.</p>" +
                "<table style=\"border-collapse: collapse; width: 100%; margin: 16px 0;\">" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Channel status</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0; color: #388e3c;\"><strong>RESTORED</strong></td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Restored at</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">" + nowEn + "</td></tr>" +
                "<tr><td style=\"padding: 8px 12px; background: #f5f5f5; font-weight: 600; border: 1px solid #e0e0e0;\">Downtime period</td>" +
                "<td style=\"padding: 8px 12px; border: 1px solid #e0e0e0;\">since " + downSinceEn + "</td></tr>" +
                "</table>" +
                "<p>No action is required.</p>";
    }
}
