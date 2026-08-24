package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.model.NotificationType;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.NotificationTypeRepository;
import com.foxconn.smtchangeover.repository.UserNotificationModuleRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BomNotificationService {

    private static final String TYPE_BOM_CREATED = "BOM_CREATED";
    private static final String TYPE_BOM_UPDATED = "BOM_UPDATED";

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notifyBomCreated(Bom bom) {
        sendNotification(bom, false);
    }

    @Transactional
    public void notifyBomUpdated(Bom bom) {
        sendNotification(bom, true);
    }

    private void sendNotification(Bom bom, boolean isUpdate) {
        try {
            List<User> recipients = resolveRecipients();
            if (recipients.isEmpty()) return;

            String typeCode = isUpdate ? TYPE_BOM_UPDATED : TYPE_BOM_CREATED;
            String subjectPt = isUpdate ? "BOM Atualizada" : "Nova BOM";
            String messagePt = (isUpdate ? "BOM atualizada" : "Nova BOM") + " - *" + bom.getPartNumber() + "*";
            String subjectEn = isUpdate ? "BOM Updated" : "New BOM";
            String messageEn = (isUpdate ? "BOM updated" : "New BOM") + " - *" + bom.getPartNumber() + "*";
            String emailSubjectPt = String.format("%s - %s", emailSubjectPrefix,  subjectPt);
            String emailSubjectEn = String.format("%s - " + (isUpdate ? "BOM Updated" : "New BOM"), emailSubjectPt);

            NotificationType type = findOrCreateType(typeCode, subjectPt);

            List<NotificationRecipientDTO.Request> recipientRequests =
                    buildRecipientRequests(recipients, bom, isUpdate, subjectPt, messagePt, subjectEn, messageEn, emailSubjectPt, emailSubjectEn);

            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.BOM)
                    .contextId(bom.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build();

            notificationService.createAndSend(request);
            log.info("[BOM-NOTIFICATION] {} enviado para {} destinatários | BOM={}", typeCode, recipients.size(), bom.getId());
        } catch (Exception e) {
            log.error("[BOM-NOTIFICATION] Falha | BOM={} error={}", bom.getId(), e.getMessage(), e);
        }
    }

    private List<User> resolveRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("PRODUCTS");
        List<User> adminUsers = userRepository.findAllAdminUsers();
        Set<String> seen = new HashSet<>();
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        for (User u : adminUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        return result;
    }

    private List<NotificationRecipientDTO.Request> buildRecipientRequests(List<User> recipients,
                                                                          Bom bom,
                                                                          boolean isUpdate,
                                                                          String subjectPt,
                                                                          String messagePt,
                                                                          String subjectEn,
                                                                          String messageEn,
                                                                          String emailSubjectPt,
                                                                          String emailSubjectEn) {
        List<NotificationRecipientDTO.Request> requests = new ArrayList<>();
        for (User u : recipients) {
            String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
            requests.add(NotificationRecipientDTO.Request.builder()
                    .employeeId(u.getRegistrationNumber())
                    .requiresAck(false)
                    .showActionButton(false)
                    .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                    .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                            subjectPt,
                            messagePt,
                            subjectEn,
                            messageEn,
                            emailSubjectPt,
                            buildPtBody(fullName, bom, isUpdate),
                            emailSubjectEn,
                            buildEnBody(fullName, bom, isUpdate)
                    ))
                    .build());
        }
        return requests;
    }

    private String buildPtBody(String fullName, Bom bom, boolean isUpdate) {
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                isUpdate ? "Uma BOM foi atualizada no Change Over Control."
                        : "Uma nova BOM foi cadastrada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("Part Number", bom.getPartNumber()),
                        NotificationMessageBuilder.field("Revisão da BOM", bom.getBomRevision()),
                        NotificationMessageBuilder.field("Grupo", bom.getGroups()),
                        NotificationMessageBuilder.field("Versão", bom.getVersion())
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildEnBody(String fullName, Bom bom, boolean isUpdate) {
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                isUpdate ? "A BOM has been updated in Change Over Control."
                        : "A new BOM has been registered in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("Part Number", bom.getPartNumber()),
                        NotificationMessageBuilder.field("BOM revision", bom.getBomRevision()),
                        NotificationMessageBuilder.field("Group", bom.getGroups()),
                        NotificationMessageBuilder.field("Version", bom.getVersion())
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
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
