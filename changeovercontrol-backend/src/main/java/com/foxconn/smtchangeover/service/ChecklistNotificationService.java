package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientMessageDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistPendingEvent;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistNotificationService {

    /**
     * Código do NotificationType para destinatários do tipo OBSERVER no fluxo de aprovação.
     * Sem retry — notificação enviada apenas uma vez.
     */
    private static final String TYPE_OBSERVER = "APPROVAL_FLOW_OBSERVER";

    /**
     * Código do NotificationType para destinatários que precisam aprovar no fluxo de aprovação.
     * Retry diário às 7h até o usuário acessar o link.
     */
    private static final String TYPE_APPROVE = "APPROVAL_FLOW_APPROVE";

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final ChecklistRepository checklistRepository;
    private final UserReviewChecklistRepository userReviewChecklistRepository;
    private final ActionLinkRepository actionLinkRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final EmployeeRepository employeeRepository;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    /**
     * Ouve o evento ChecklistPendingEvent após o commit da transação que salvou o checklist.
     * Executa de forma assíncrona para não bloquear a resposta da API.
     * A nova thread abre sua própria transação, permitindo lazy loading normalmente.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onChecklistPending(ChecklistPendingEvent event) {
        notifyChecklistPending(event.checklistId());
    }

    private void notifyChecklistPending(Long checklistId) {
        Checklist checklist = checklistRepository.findById(checklistId).orElse(null);

        if (checklist == null) {
            log.warn("Checklist {} not found, skipping notification", checklistId);
            return;
        }

        // Use the frozen UserReviewChecklist snapshot (created just before this event fires)
        List<UserReviewChecklist> reviews = userReviewChecklistRepository.findAllByChecklist(checklist);
        if (reviews == null || reviews.isEmpty()) {
            log.warn("No UserReviewChecklist records found for checklist {}, skipping notification", checklistId);
            return;
        }

        String sendWppDate = LocalDateTime.now().format(DATE_FORMATTER);
        Employee sender = employeeRepository.findById(checklist.getUpdatedBy())
                .orElseThrow(() -> new EntityNotFoundException("User not found " + checklist.getUpdatedBy()));

        NotificationType observerType = findOrCreateType(TYPE_OBSERVER, null, null);
        NotificationType approveType  = findOrCreateType(TYPE_APPROVE, 24, null);

        String templateName = checklist.getTemplateName();
        String actionUrlTemplate = frontendUrl + "/change-over-control/checklist/{routeType}/" + checklistId;

        List<NotificationRecipientDTO.Request> observerRecipients = new ArrayList<>();
        List<NotificationRecipientDTO.Request> approveRecipients  = new ArrayList<>();

        for (UserReviewChecklist review : reviews) {
            User titularUser = review.getUser();

            if (titularUser == null) {
                log.warn("UserReviewChecklist {} has no user to notify, skipping", review.getId());
                continue;
            }

            UserResponsibility responsibility = review.getResponsibilty();
            boolean isObserver = responsibility == UserResponsibility.OBSERVER;

            String pushSubject = isObserver
                    ? "Template enviado para análise"
                    : "Template aguardando sua análise";
            String pushMessage = "Template aguardando aprovação - *" + templateName + "*";

            String pushSubjectEn = isObserver
                    ? "Template sent for analysis"
                    : "Template waiting your analysis";
            String pushMessageEn = "Template waiting approbation - *" + templateName + "*";

            NotificationRecipientDTO.Request recipientRequest = NotificationRecipientDTO.Request.builder()
                    .employeeId(titularUser.getRegistrationNumber())
                    .role(responsibility)
                    .requiresAck(!isObserver)
                    .showActionButton(true)
                    .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                    .messages(List.of(
                            NotificationRecipientMessageDTO.Request.builder()
                                    .channel(NotificationChannel.PUSH_IN)
                                    .languageCode(LanguageRef.PT_BR.getCode())
                                    .subject(pushSubject)
                                    .message(pushMessage)
                                    .build(),
                            NotificationRecipientMessageDTO.Request.builder()
                                    .channel(NotificationChannel.PUSH_IN)
                                    .languageCode(LanguageRef.EN.getCode())
                                    .subject(pushSubjectEn)
                                    .message(pushMessageEn)
                                    .build(),
                            NotificationRecipientMessageDTO.Request.builder()
                                    .channel(NotificationChannel.EMAIL)
                                    .languageCode(LanguageRef.PT_BR.getCode())
                                    .subject(String.format("%s - Análise Template Checklist", emailSubjectPrefix))
                                    .message(buildBodyHtml(titularUser.getEmployee().getFullName(), templateName, sender.getFullName(), sendWppDate, !isObserver, "pt"))
                                    .build(),
                            NotificationRecipientMessageDTO.Request.builder()
                                    .channel(NotificationChannel.EMAIL)
                                    .languageCode(LanguageRef.EN.getCode())
                                    .subject(String.format("%s - Checklist Template Analysis", emailSubjectPrefix))
                                    .message(buildBodyHtml(titularUser.getEmployee().getFullName(), templateName, sender.getFullName(), sendWppDate, !isObserver, "en"))
                                    .build()
                    ))
                    .build();

            if (isObserver) {
                observerRecipients.add(recipientRequest);
            } else {
                approveRecipients.add(recipientRequest);
            }

            // ADDED: if there is an active substitute today, they also receive a literal copy of
            // the titular's notification above (same messages, addressed to the titular's name).
            addSubstituteCopyIfActive(review, recipientRequest, isObserver, observerRecipients, approveRecipients);
        }

        String triggeredBy = checklist.getUpdatedBy() != null ? checklist.getUpdatedBy() : "system";

        if (!observerRecipients.isEmpty()) {
            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(observerType.getId())
                    .contextType(NotificationContextType.CHECKLIST)
                    .contextId(checklistId)
                    .actionUrlTemplate(actionUrlTemplate.replace("{routeType}", "view"))
                    .triggeredByEmployeeId(triggeredBy)
                    .invalidateLinkOnOpen(false)
                    .sendEmail(true)
                    .sendInApp(true)
                    .recipients(observerRecipients)
                    .build();
            notificationService.createAndSend(request);
            log.info("Sent OBSERVER notifications for checklist {} to {} recipients", checklistId, observerRecipients.size());
        }

        if (!approveRecipients.isEmpty()) {
            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(approveType.getId())
                    .contextType(NotificationContextType.CHECKLIST)
                    .contextId(checklistId)
                    .actionUrlTemplate(actionUrlTemplate.replace("{routeType}", "validate"))
                    .triggeredByEmployeeId(triggeredBy)
                    .invalidateLinkOnOpen(false)
                    .sendEmail(true)
                    .sendInApp(true)
                    .recipients(approveRecipients)
                    .build();
            notificationService.createAndSend(request);
            log.info("Sent APPROVE notifications for checklist {} to {} recipients", checklistId, approveRecipients.size());
        }
    }

    /**
     * ADDED: se o titular do {@code review} possui uma ausência em vigência hoje com substituto
     * cadastrado, adiciona à lista correspondente (observer/approve) uma cópia literal do
     * {@code titularRecipientRequest} já montado — mesmas mensagens (mesmo nome do titular no corpo),
     * apenas endereçada ao substituto (employeeId trocado).
     */
    private void addSubstituteCopyIfActive(UserReviewChecklist review,
                                            NotificationRecipientDTO.Request titularRecipientRequest,
                                            boolean isObserver,
                                            List<NotificationRecipientDTO.Request> observerRecipients,
                                            List<NotificationRecipientDTO.Request> approveRecipients) {
        User substituteUser = review.getTemporaryRegistration() != null
                ? review.getTemporaryRegistration().getUser()
                : null;

        if (substituteUser == null) {
            return;
        }

        NotificationRecipientDTO.Request substituteCopyRequest = NotificationRecipientDTO.Request.builder()
                .employeeId(substituteUser.getRegistrationNumber())
                .role(titularRecipientRequest.getRole())
                .requiresAck(titularRecipientRequest.isRequiresAck())
                .showActionButton(titularRecipientRequest.isShowActionButton())
                .channels(titularRecipientRequest.getChannels())
                .messages(titularRecipientRequest.getMessages())
                .build();

        (isObserver ? observerRecipients : approveRecipients).add(substituteCopyRequest);
    }

    /**
     * Invalida o link de ação de um usuário específico relacionado a um checklist
     * e persiste a resposta do usuário em NotificationRecipient.responseType.
     *
     * @param registrationNumber registrationNumber do usuário que respondeu
     * @param checklistId        id do checklist relacionado
     * @param responseType       resposta do usuário a ser persistida
     */
    @Transactional
    public void invalidateLinkForUser(String registrationNumber, Long checklistId, String responseType) {

        List<ActionLink> links = actionLinkRepository.findActiveByContextAndEmployee(
                NotificationContextType.CHECKLIST, checklistId, registrationNumber);

        LocalDateTime now = LocalDateTime.now();
        for (ActionLink link : links) {
            link.setUsedAt(now);
            actionLinkRepository.save(link);
        }

        List<NotificationRecipient> recipients = notificationRecipientRepository.findByContextAndEmployee(
                NotificationContextType.CHECKLIST, checklistId, registrationNumber);

        for (NotificationRecipient recipient : recipients) {
            recipient.setStatus(NotificationRecipientStatus.ACKNOWLEDGED);
            recipient.setResponseAt(now);
            recipient.setResponseType(responseType);
            recipient.setNextRetryAt(null);
            notificationRecipientRepository.save(recipient);
        }

        log.info("Invalidated {} action link(s) and acknowledged {} recipient(s) for checklist {} user {}",
                links.size(), recipients.size(), checklistId, registrationNumber);
    }

    /**
     * Invalida os links de ação de uma lista de usuários relacionados a um checklist.
     * O responseType só é persistido se o campo ainda não tiver valor no momento da execução.
     *
     * @param registrationNumbers lista de registrationNumbers dos usuários
     * @param checklistId         id do checklist relacionado
     * @param responseType        resposta a persistir, apenas se o campo ainda estiver vazio
     */
    @Transactional
    public void invalidateLinksForUsers(List<String> registrationNumbers, Long checklistId, String responseType) {
        List<String> employeeIds = registrationNumbers;

        List<ActionLink> links = actionLinkRepository.findActiveByContextAndEmployees(
                NotificationContextType.CHECKLIST, checklistId, employeeIds);

        LocalDateTime now = LocalDateTime.now();
        for (ActionLink link : links) {
            link.setUsedAt(now);
            actionLinkRepository.save(link);
        }

        List<NotificationRecipient> recipients = notificationRecipientRepository.findByContextAndEmployees(
                NotificationContextType.CHECKLIST, checklistId, employeeIds);

        for (NotificationRecipient recipient : recipients) {
            recipient.setStatus(NotificationRecipientStatus.ACKNOWLEDGED);
            recipient.setResponseAt(now);
            recipient.setNextRetryAt(null);
            if (recipient.getResponseType() == null || recipient.getResponseType().isBlank()) {
                recipient.setResponseType(responseType);
            }
            notificationRecipientRepository.save(recipient);
        }

        log.info("Invalidated {} action link(s) and acknowledged {} recipient(s) for checklist {} users {}",
                links.size(), recipients.size(), checklistId, employeeIds);
    }

    /**
     * Builds the HTML content block for the email body (intro line + checklist fields).
     * The action button is added by NotificationService based on the showActionButton flag.
     */
    private String buildBodyHtml(String recipientName, String templateName,
                                  String requester, String sentAt, boolean isApprove, String lang) {
        boolean isPt = !"en".equalsIgnoreCase(lang);
        StringBuilder html = new StringBuilder();
        String gretings = isPt?"Olá ":"Hello ";

        html.append("<p style=\"margin: 0 0 12px 0;\">")
                .append(gretings)
                .append("<strong>").append(escapeHtml(recipientName)).append("</strong>,")
                .append("</p>");


        String intro = isPt
                ? (isApprove ? "O template de checklist abaixo foi enviado para sua análise:"
                             : "O template checklist abaixo foi enviado para análise:")
                : (isApprove ? "The checklist template below has been sent for your review:"
                             : "The checklist template below has been sent for review:");
        html.append("<p style=\"margin: 0 0 16px 0;\">").append(intro).append("</p>");

        // Checklist fields
        if (templateName != null) {
            String label = isPt ? "Template" : "Template";
            html.append("<p style=\"margin: 0 0 4px 0;\"><strong>").append(label).append(":</strong> ")
                    .append(escapeHtml(templateName)).append("</p>");
        }
        if (requester != null) {
            String label = isPt ? "Solicitante" : "Requester";
            html.append("<p style=\"margin: 0 0 4px 0;\"><strong>").append(label).append(":</strong> ")
                    .append(escapeHtml(requester)).append("</p>");
        }
        if (sentAt != null) {
            String label = isPt ? "Data de envio" : "Sent at";
            html.append("<p style=\"margin: 0 0 16px 0;\"><strong>").append(label).append(":</strong> ")
                    .append(escapeHtml(sentAt)).append("</p>");
        }

        return html.toString();
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    private NotificationType findOrCreateType(String code, Integer retryIntervalHours, Integer maxRetries) {
        return notificationTypeRepository.findByCode(code)
                .orElseGet(() -> {
                    NotificationType type = NotificationType.builder()
                            .code(code)
                            .description(code.replace('_', ' ').toLowerCase())
                            .defaultRetryIntervalHours(retryIntervalHours)
                            .defaultMaxRetries(maxRetries)
                            .build();
                    return notificationTypeRepository.save(type);
                });
    }

}
