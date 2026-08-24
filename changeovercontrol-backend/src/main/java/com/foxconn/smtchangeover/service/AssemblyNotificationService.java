package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.Assembly;
import com.foxconn.smtchangeover.model.NotificationType;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.WorkOrder;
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
public class AssemblyNotificationService {

    private static final String TYPE_ASSEMBLY_STARTED = "ASSEMBLY_STARTED";
    private static final String TYPE_ASSEMBLY_FINISHED = "ASSEMBLY_FINISHED";

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notifyAssemblyStarted(Assembly assembly) {
        String message = buildMessage("Montagem iniciada", assembly);
        sendNotification(assembly, TYPE_ASSEMBLY_STARTED, "Montagem Iniciada", "Assembly Started", message, false);
    }

    @Transactional
    public void notifyAssemblyFinished(Assembly assembly) {
        String message = buildMessage("Montagem concluída", assembly);
        sendNotification(assembly, TYPE_ASSEMBLY_FINISHED, "Montagem Concluída", "Assembly Completed", message, true);
    }

    private String buildMessage(String prefix, Assembly assembly) {
        if (assembly.getWorkOrder() == null) return prefix;
        String ref = assembly.getWorkOrder().getPartNumber() != null
                ? assembly.getWorkOrder().getPartNumber()
                : assembly.getWorkOrder().getWoSapNumber();
        return prefix + " - *" + ref + "*";
    }

    private void sendNotification(Assembly assembly,
                                  String typeCode,
                                  String subjectPt,
                                  String subjectEn,
                                  String message,
                                  boolean finished) {
        try {
            List<User> recipients = resolveRecipients();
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
                                message,
                                "TODO",
                                "TODO",
                                String.format("%s - %s", emailSubjectPrefix, subjectPt),
                                buildPtBody(fullName, assembly, finished),
                                String.format("%s - %s", emailSubjectPrefix, subjectEn),
                                buildEnBody(fullName, assembly, finished)
                        ))
                        .build());
            }

            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.ASSEMBLY)
                    .contextId(assembly.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build();

            notificationService.createAndSend(request);
            log.info("[ASSEMBLY-NOTIFICATION] {} enviado para {} destinatários | Assembly={}", typeCode, recipients.size(), assembly.getId());
        } catch (Exception e) {
            log.error("[ASSEMBLY-NOTIFICATION] Falha | Assembly={} error={}", assembly.getId(), e.getMessage(), e);
        }
    }

    private String buildPtBody(String fullName, Assembly assembly, boolean finished) {
        WorkOrder wo = assembly.getWorkOrder();
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                finished ? "Uma montagem foi concluída no Change Over Control."
                        : "Uma montagem foi iniciada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("W.O SAP", wo != null ? wo.getWoSapNumber() : null),
                        NotificationMessageBuilder.field("Part Number", wo != null ? wo.getPartNumber() : null),
                        NotificationMessageBuilder.field("Linha SMT", wo != null ? wo.getSmtLine() : null),
                        NotificationMessageBuilder.field("Status", assembly.getStatus()),
                        NotificationMessageBuilder.field("Material recebido", assembly.getMaterialReceivedPercentage() != null ? assembly.getMaterialReceivedPercentage() + "%" : null),
                        NotificationMessageBuilder.field("Double check", assembly.getDoubleCheckPercentage() != null ? assembly.getDoubleCheckPercentage() + "%" : null)
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildEnBody(String fullName, Assembly assembly, boolean finished) {
        WorkOrder wo = assembly.getWorkOrder();
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                finished ? "An assembly has been completed in Change Over Control."
                        : "An assembly has been started in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("SAP W.O", wo != null ? wo.getWoSapNumber() : null),
                        NotificationMessageBuilder.field("Part Number", wo != null ? wo.getPartNumber() : null),
                        NotificationMessageBuilder.field("SMT Line", wo != null ? wo.getSmtLine() : null),
                        NotificationMessageBuilder.field("Status", assembly.getStatus()),
                        NotificationMessageBuilder.field("Material received", assembly.getMaterialReceivedPercentage() != null ? assembly.getMaterialReceivedPercentage() + "%" : null),
                        NotificationMessageBuilder.field("Double check", assembly.getDoubleCheckPercentage() != null ? assembly.getDoubleCheckPercentage() + "%" : null)
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
    }

    private List<User> resolveRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("KITTING_ASSEMBLY");
        List<User> adminUsers = userRepository.findAllAdminUsers();
        Set<String> seen = new HashSet<>();
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        for (User u : adminUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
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
