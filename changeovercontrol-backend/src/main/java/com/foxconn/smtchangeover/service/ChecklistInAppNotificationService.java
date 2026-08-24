package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationEndDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.model.NotificationType;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserReviewChecklist;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.repository.ChecklistRepository;
import com.foxconn.smtchangeover.repository.NotificationTypeRepository;
import com.foxconn.smtchangeover.repository.UserNotificationModuleRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.repository.UserReviewChecklistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistInAppNotificationService {

    private static final String TYPE_CHECKLIST_PENDING        = "CHECKLIST_PENDING_INAPP";
    private static final String TYPE_CHECKLIST_APPROVED       = "CHECKLIST_APPROVED_INAPP";
    private static final String TYPE_CHECKLIST_REJECTED       = "CHECKLIST_REJECTED_INAPP";
    private static final String TYPE_CHECKLIST_OP_STARTED     = "CHECKLIST_OP_STARTED_INAPP";
    private static final String TYPE_CHECKLIST_OP_FINISHED    = "CHECKLIST_OP_FINISHED_INAPP";

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;
    private final ChecklistRepository checklistRepository;
    private final UserReviewChecklistRepository userReviewChecklistRepository;
    private final ChecklistOperationRepository checklistOperationRepository;

    // ── Checklist Template ────────────────────────────────────────────────────

    @Transactional
    public void notifyChecklistPending(Long checklistId) {
        Checklist checklist = checklistRepository.findById(checklistId).orElse(null);
        if (checklist == null) {
            log.warn("[CHECKLIST-INAPP] Checklist {} não encontrado, ignorando notificação", checklistId);
            return;
        }

        // Usuários já no fluxo de aprovação (titular e, se houver, substituto — ambos recebem
        // notificação específica de ChecklistNotificationService). Excluí-los aqui evita duplicata.
        Set<String> flowUserRegs = userReviewChecklistRepository.findAllByChecklist(checklist)
                .stream()
                .flatMap(urc -> {
                    User titular = urc.getUser();
                    User substitute = urc.getTemporaryRegistration() != null
                            ? urc.getTemporaryRegistration().getUser()
                            : null;
                    return Stream.of(titular, substitute);
                })
                .filter(Objects::nonNull)
                .map(User::getRegistrationNumber)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        sendNotification(checklist, TYPE_CHECKLIST_PENDING,
                "Template de Checklist aguardando de Aprovação", "Checklist Template awaiting Approval",
                "Template de Checklist aguardando aprovação", "Checklist Template awaiting approval",
                buildMessage("Template Checklist aguardando aprovação", checklist),
                buildMessage("Checklist Template awaiting approval", checklist),
                resolveChecklistRecipients(flowUserRegs));
    }

    @Transactional
    public void notifyChecklistApproved(Checklist checklist) {
        sendNotification(checklist, TYPE_CHECKLIST_APPROVED, "Template de Checklist Aprovado", "Checklist Template Approved",
                "Template de Checklist aprovado", "Checklist Template approved",
                buildMessage("Template de Checklist aprovado", checklist),
                buildMessage("Checklist Template approved", checklist),
                resolveChecklistRecipients(Set.of()));
    }

    @Transactional
    public void notifyChecklistRejected(Checklist checklist) {
        sendNotification(checklist, TYPE_CHECKLIST_REJECTED,
                "Template de Checklist Reprovado", "Checklist Template Rejected",
                "Template de Checklist reprovado pelo responsável", "Checklist Template rejected by reviewer",
                buildMessage("Template de Checklist reprovado", checklist),
                buildMessage("Checklist Template denied", checklist),
                resolveChecklistRecipients(Set.of()));
    }

    // ── Checklist Operation (Execução) ────────────────────────────────────────

    @Transactional
    public void notifyChecklistOperationStarted(ChecklistOperationStartDTO data) {
        ChecklistOperation op = checklistOperationRepository.findById(data.getIdChecklistOperation()).orElse(null);
        if (op == null) {
            log.warn("[CHECKLIST-INAPP] ChecklistOperation {} não encontrada, ignorando", data.getIdChecklistOperation());
            return;
        }

        String partNumber = op.getPartNumber() != null ? op.getPartNumber() : "-";
        String smtLine    = op.getSmtLine()    != null ? op.getSmtLine()    : data.getLinhaSmt();
        String messagePt    = "Execução de checklist iniciada - *" + partNumber + "*";
        String messageEn    = "Checklist Execution started - *" + partNumber + "*";
        String subjectPt  = "Execução de Checklist Iniciada";
        String subjectEn  = "Checklist Execution Started";

        List<User> recipients = resolveOperatorRecipients();
        if (recipients.isEmpty()) return;

        NotificationType type = findOrCreateType(TYPE_CHECKLIST_OP_STARTED, subjectPt);
        List<NotificationRecipientDTO.Request> recipientRequests = new ArrayList<>();
        for (User u : recipients) {
            String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
            recipientRequests.add(NotificationRecipientDTO.Request.builder()
                    .employeeId(u.getRegistrationNumber())
                    .requiresAck(false)
                    .showActionButton(false)
                    .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                    .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                            subjectPt, messagePt,
                            subjectEn, messageEn,
                            String.format("%s - %s", emailSubjectPrefix, subjectPt),
                            NotificationMessageBuilder.simpleBody("Olá", fullName,
                                    "Uma execução de checklist foi iniciada.",
                                    List.of(
                                            NotificationMessageBuilder.field("Part Number", partNumber),
                                            NotificationMessageBuilder.field("Linha SMT", smtLine)
                                    ), frontendUrl, "Acessar o sistema", LanguageRef.PT_BR),
                            String.format("%s - %s", emailSubjectPrefix, subjectEn),
                            NotificationMessageBuilder.simpleBody("Hello", fullName,
                                    "A checklist execution has been started.",
                                    List.of(
                                            NotificationMessageBuilder.field("Part Number", partNumber),
                                            NotificationMessageBuilder.field("SMT Line", smtLine)
                                    ), frontendUrl, "Access the system", LanguageRef.EN)
                    ))
                    .build());
        }

        notificationService.createAndSend(NotificationDTO.Request.builder()
                .typeId(type.getId())
                .contextType(NotificationContextType.CHECKLIST_OPERATION)
                .contextId(op.getId())
                .sendEmail(true)
                .sendInApp(true)
                .invalidateLinkOnOpen(false)
                .recipients(recipientRequests)
                .build());
        log.info("[CHECKLIST-INAPP] Operação iniciada enviada para {} destinatários | op={}", recipients.size(), op.getId());
    }

    @Transactional
    public void notifyChecklistOperationFinished(ChecklistOperationEndDTO data) {
        ChecklistOperation op = checklistOperationRepository.findById(data.getId()).orElse(null);
        if (op == null) {
            log.warn("[CHECKLIST-INAPP] ChecklistOperation {} não encontrada, ignorando", data.getId());
            return;
        }

        String partNumber = op.getPartNumber() != null ? op.getPartNumber() : "-";
        String smtLine    = op.getSmtLine()    != null ? op.getSmtLine()    : "-";
        String messagePt    = "Execução de checklist concluída - *" + partNumber + "*";
        String messageEn    = "Checklist Execution finished - *" + partNumber + "*";
        String subjectPt  = "Execução de Checklist Concluída";
        String subjectEn  = "Checklist Execution Finished";

        List<User> recipients = resolveOperatorRecipients();
        if (recipients.isEmpty()) return;

        NotificationType type = findOrCreateType(TYPE_CHECKLIST_OP_FINISHED, subjectPt);
        List<NotificationRecipientDTO.Request> recipientRequests = new ArrayList<>();
        for (User u : recipients) {
            String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
            recipientRequests.add(NotificationRecipientDTO.Request.builder()
                    .employeeId(u.getRegistrationNumber())
                    .requiresAck(false)
                    .showActionButton(false)
                    .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                    .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                            subjectPt, messagePt,
                            subjectEn, messageEn,
                            String.format("%s - %s", emailSubjectPrefix, subjectPt),
                            NotificationMessageBuilder.simpleBody("Olá", fullName,
                                    "Uma execução de checklist foi concluída.",
                                    List.of(
                                            NotificationMessageBuilder.field("Part Number", partNumber),
                                            NotificationMessageBuilder.field("Linha SMT", smtLine),
                                            NotificationMessageBuilder.field("Itens concluídos",
                                                    data.getCompletedItems() + " / " + data.getTotalItems())
                                    ), frontendUrl, "Acessar o sistema", LanguageRef.PT_BR),
                            String.format("%s - %s", emailSubjectPrefix, subjectEn),
                            NotificationMessageBuilder.simpleBody("Hello", fullName,
                                    "A checklist execution has been finished.",
                                    List.of(
                                            NotificationMessageBuilder.field("Part Number", partNumber),
                                            NotificationMessageBuilder.field("SMT Line", smtLine),
                                            NotificationMessageBuilder.field("Completed items",
                                                    data.getCompletedItems() + " / " + data.getTotalItems())
                                    ), frontendUrl, "Access the system", LanguageRef.EN)
                    ))
                    .build());
        }

        notificationService.createAndSend(NotificationDTO.Request.builder()
                .typeId(type.getId())
                .contextType(NotificationContextType.CHECKLIST_OPERATION)
                .contextId(op.getId())
                .sendEmail(true)
                .sendInApp(true)
                .invalidateLinkOnOpen(false)
                .recipients(recipientRequests)
                .build());
        log.info("[CHECKLIST-INAPP] Operação concluída enviada para {} destinatários | op={}", recipients.size(), op.getId());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String buildMessage(String prefix, Checklist checklist) {
        String name = checklist.getTemplateName();
        return prefix + " - *" + name + "*";
    }

    private void sendNotification(Checklist checklist,
                                  String typeCode,
                                  String subjectPt,
                                  String subjectEn,
                                  String introPt,
                                  String introEn,
                                  String messagePt,
                                  String messageEn,
                                  List<User> recipients) {
        try {
            if (recipients.isEmpty()) return;

            NotificationType type = findOrCreateType(typeCode, subjectPt);
            List<NotificationRecipientDTO.Request> recipientRequests = new ArrayList<>();
            for (User u : recipients) {
                String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
                recipientRequests.add(NotificationRecipientDTO.Request.builder()
                        .employeeId(u.getRegistrationNumber())
                        .requiresAck(false)
                        .showActionButton(false)
                        .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                        .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                                subjectPt,
                                messagePt,
                                subjectEn,
                                messageEn,
                                String.format("%s - %s", emailSubjectPrefix, subjectPt),
                                buildBody(fullName, checklist, introPt, true),
                                String.format("%s - %s", emailSubjectPrefix, subjectEn),
                                buildBody(fullName, checklist, introEn, false)
                        ))
                        .build());
            }

            notificationService.createAndSend(NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.CHECKLIST)
                    .contextId(checklist.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build());
            log.info("[CHECKLIST-INAPP] {} enviado para {} destinatários | Checklist={}", typeCode, recipients.size(), checklist.getId());
        } catch (Exception e) {
            log.error("[CHECKLIST-INAPP] Falha | Checklist={} error={}", checklist.getId(), e.getMessage(), e);
        }
    }

    private String buildBody(String fullName, Checklist checklist, String intro, boolean isPt) {
        return NotificationMessageBuilder.simpleBody(
                isPt ? "Olá" : "Hello",
                fullName,
                intro + ".",
                List.of(NotificationMessageBuilder.field("Template", checklist.getTemplateName())),
                frontendUrl,
                isPt ? "Acessar o sistema" : "Access the system",
                isPt ? LanguageRef.PT_BR : LanguageRef.EN
        );
    }

    /** Destinatários do módulo CHECKLIST_MANAGEMENT + admins, excluindo os registros informados. */
    private List<User> resolveChecklistRecipients(Set<String> exclude) {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("CHECKLIST_MANAGEMENT");
        List<User> adminUsers  = userRepository.findAllAdminUsers();
        Set<String> seen = new HashSet<>(exclude);
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        for (User u : adminUsers)  if (seen.add(u.getRegistrationNumber())) result.add(u);
        return result;
    }

    /** Destinatários do módulo CHECKLIST_OPERATOR + admins. */
    private List<User> resolveOperatorRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("CHECKLIST_OPERATOR");
        List<User> adminUsers  = userRepository.findAllAdminUsers();
        Set<String> seen = new HashSet<>();
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        for (User u : adminUsers)  if (seen.add(u.getRegistrationNumber())) result.add(u);
        return result;
    }

    private NotificationType findOrCreateType(String code, String description) {
        return notificationTypeRepository.findByCode(code)
                .orElseGet(() -> notificationTypeRepository.save(
                        NotificationType.builder()
                                .code(code)
                                .description(description)
                                .defaultRetryIntervalHours(null)
                                .defaultMaxRetries(null)
                                .build()));
    }
}
