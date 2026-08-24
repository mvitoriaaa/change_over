package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import com.foxconn.smtchangeover.model.TemporaryRegistration;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Envia e-mails de alerta individuais para cada usuário responsável por um nível
 * de escalada AUTO_SCALE, no momento em que o nível é agendado na fila.
 *
 * Não cria registros de Notification/NotificationRecipient — usa MailService diretamente
 * para evitar interferência com o scheduler de retry de notificações.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistAlertEmailService {

    private static final String TABLE_STYLE  = "border-collapse: collapse; width: 100%; margin: 16px 0;";
    private static final String HEADER_CELL  = "padding: 8px 12px; background: #0077ff; color: #ffffff; border: 1px solid #e0e0e0; text-align: left;";
    private static final String VALUE_CELL   = "padding: 8px 12px; border: 1px solid #e0e0e0;";
    private static final String EVEN_CELL    = "padding: 8px 12px; border: 1px solid #e0e0e0; background: #ffffff;";
    private static final String ODD_CELL     = "padding: 8px 12px; border: 1px solid #e0e0e0; background: #f5f5f5;";

    private final MailService mailService;
    private final AbsenceSignService absenceSignService;

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    public record ItemForEmail(long code, String description, long delayMinutes) {}

    /**
     * Sends a personalized PT+EN alert email to each user in the escalation level.
     * Errors per-user are caught and logged — they never abort the overall alert flow.
     */
    public void sendLevelAlertEmails(
            List<UserRegistration> levelUsers,
            List<ItemForEmail> delayedItems,
            int level,
            String smtLineName,
            String partNumber,
            Long overallDelayMinutes) {

        if (levelUsers == null || levelUsers.isEmpty()) return;

        for (UserRegistration reg : levelUsers) {
            try {
                if (reg.getUser() == null || reg.getUser().getEmployee() == null) continue;
                String email = reg.getUser().getEmployee().getCorporateEmail();
                String fullName = reg.getUser().getEmployee().getFullName();
                if (email == null || email.isBlank()) {
                    log.warn("[ChecklistAlertEmail] Sem e-mail corporativo | nível={} | user={}", level,
                            reg.getUser().getRegistrationNumber());
                    continue;
                }
                if (fullName == null || fullName.isBlank()) fullName = reg.getUser().getRegistrationNumber();

                String subject = emailSubjectPrefix + " - [Alerta de Escalada] Part Number: " + partNumber + " | Linha SMT: " + smtLineName;

                MailLangContentDTO ptContent = new MailLangContentDTO(
                        subject,
                        buildPtBody(fullName, smtLineName, partNumber, overallDelayMinutes, delayedItems),
                        null);
                MailLangContentDTO enContent = new MailLangContentDTO(
                        emailSubjectPrefix+ " - [Escalation Alert] Part Number: " + partNumber + " | SMT Line: " + smtLineName,
                        buildEnBody(fullName, smtLineName, partNumber, overallDelayMinutes, delayedItems),
                        null);

                mailService.sendTemplateEmail(email, subject, ptContent, enContent,
                        Optional.of("[ChecklistAlertEmail] partNumber=" + partNumber + " | smtLine=" + smtLineName));

                log.info("[ChecklistAlertEmail] Enviado | nível={} | to={} | partNumber={} | itens={}",
                        level, email, partNumber, delayedItems.size());

                sendCopyToActiveSubstitute(reg, fullName, email, subject, ptContent, enContent, level, partNumber, smtLineName);

            } catch (Exception e) {
                log.error("[ChecklistAlertEmail] Falha ao enviar e-mail | nível={} | error={}", level, e.getMessage(), e);
            }
        }
    }

    /**
     * Se o titular ({@code reg}) possui uma ausência em vigência hoje com substituto, envia ao
     * substituto uma cópia literal do e-mail já enviado ao titular — mesmo assunto e corpo,
     * endereçado ao nome do titular, apenas entregue no e-mail do substituto.
     */
    private void sendCopyToActiveSubstitute(UserRegistration reg, String titularFullName, String titularEmail,
                                             String subject, MailLangContentDTO ptContent, MailLangContentDTO enContent,
                                             int level, String partNumber, String smtLineName) {
        Optional<TemporaryRegistration> activeSubstituteRegistration =
                absenceSignService.getActiveSubstituteRegistration(reg, LocalDate.now());

        if (activeSubstituteRegistration.isEmpty()) return;

        User substitute = activeSubstituteRegistration.get().getUser();
        if (substitute == null || substitute.getEmployee() == null) return;

        String substituteEmail = substitute.getEmployee().getCorporateEmail();
        if (substituteEmail == null || substituteEmail.isBlank() || substituteEmail.equals(titularEmail)) {
            log.warn("[ChecklistAlertEmail] Substituto sem e-mail corporativo válido | nível={} | titular={}",
                    level, reg.getUser().getRegistrationNumber());
            return;
        }

        mailService.sendTemplateEmail(substituteEmail, subject, ptContent, enContent,
                Optional.of("[ChecklistAlertEmail] cópia p/ substituto de " + titularFullName
                        + " | partNumber=" + partNumber + " | smtLine=" + smtLineName));

        log.info("[ChecklistAlertEmail] Cópia enviada ao substituto | nível={} | to={} | titular={}",
                level, substituteEmail, reg.getUser().getRegistrationNumber());
    }

    // ── HTML builders ─────────────────────────────────────────────────────────

    private String buildPtBody(String fullName, String smtLine, String partNumber,
                                Long overallDelayMinutes, List<ItemForEmail> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("<p>Ol&aacute;, <strong>").append(esc(fullName)).append("</strong>!</p>");
        sb.append("<p>Voc&ecirc; est&aacute; recebendo este alerta pelo fluxo de escalada autom&aacute;tica ")
          .append("do <strong>Change Over Control</strong>.</p>");

        sb.append("<table style=\"").append(TABLE_STYLE).append("\">");
        labelRow(sb, "Linha SMT", esc(smtLine), false);
        labelRow(sb, "Part Number", esc(partNumber), true);
        if (overallDelayMinutes != null) {
            labelRow(sb, "Atraso geral da opera&ccedil;&atilde;o", overallDelayMinutes + " minuto(s)", false);
        }
        sb.append("</table>");

        sb.append("<p><strong>").append(items.size() == 1 ? "Atividade em atraso:" : "Atividades em atraso:").append("</strong></p>");
        itemsTable(sb, items, "C&oacute;digo", "Atividade", "Atraso");

        appendButton(sb, frontendUrl, "Acessar o sistema");
        return sb.toString();
    }

    private String buildEnBody(String fullName, String smtLine, String partNumber,
                                Long overallDelayMinutes, List<ItemForEmail> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("<p>Hello, <strong>").append(esc(fullName)).append("</strong>!</p>");
        sb.append("<p>You are receiving this alert from the automatic escalation flow ")
          .append("of <strong>Change Over Control</strong>.</p>");

        sb.append("<table style=\"").append(TABLE_STYLE).append("\">");
        labelRow(sb, "SMT Line", esc(smtLine), false);
        labelRow(sb, "Part Number", esc(partNumber), true);
        if (overallDelayMinutes != null) {
            labelRow(sb, "Overall operation delay", overallDelayMinutes + " minute(s)", false);
        }
        sb.append("</table>");

        sb.append("<p><strong>").append(items.size() == 1 ? "Delayed activity:" : "Delayed activities:").append("</strong></p>");
        itemsTable(sb, items, "Code", "Activity", "Delay");

        appendButton(sb, frontendUrl, "Access the system");
        return sb.toString();
    }

    private void labelRow(StringBuilder sb, String label, String value, boolean alt) {
        String bg = alt ? "#ffffff" : "#f5f5f5";
        sb.append("<tr>")
          .append("<td style=\"padding: 8px 12px; background: ").append(bg)
          .append("; font-weight: 600; border: 1px solid #e0e0e0;\">").append(label).append("</td>")
          .append("<td style=\"").append(VALUE_CELL).append("\">").append(value).append("</td>")
          .append("</tr>");
    }

    private void itemsTable(StringBuilder sb, List<ItemForEmail> items,
                             String codeLabel, String activityLabel, String delayLabel) {
        sb.append("<table style=\"").append(TABLE_STYLE).append("\">");
        sb.append("<tr>")
          .append("<th style=\"").append(HEADER_CELL).append(" width: 60px;\">").append(codeLabel).append("</th>")
          .append("<th style=\"").append(HEADER_CELL).append("\">").append(activityLabel).append("</th>")
          .append("<th style=\"").append(HEADER_CELL).append(" white-space: nowrap;\">").append(delayLabel).append("</th>")
          .append("</tr>");
        boolean alt = false;
        for (ItemForEmail item : items) {
            String cell = alt ? ODD_CELL : EVEN_CELL;
            sb.append("<tr>")
              .append("<td style=\"").append(cell).append(" text-align: center;\">").append(item.code()).append("</td>")
              .append("<td style=\"").append(cell).append("\">").append(esc(item.description())).append("</td>")
              .append("<td style=\"").append(cell).append(" white-space: nowrap;\">").append(item.delayMinutes()).append(" min</td>")
              .append("</tr>");
            alt = !alt;
        }
        sb.append("</table>");
    }

    private void appendButton(StringBuilder sb, String url, String label) {
        if (url == null || url.isBlank()) return;
        sb.append("<div style='text-align: center; margin: 32px 0;'>")
          .append("<a href='").append(url).append("' ")
          .append("style='background-color: #0077ff; color: white; padding: 12px 28px; ")
          .append("text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>")
          .append(label)
          .append("</a></div>");
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
