package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderNotificationService {

    private static final String TYPE_WO_CREATED = "WO_CREATED";
    private static final String TYPE_WO_CANCELLED = "WO_CANCELLED";

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notifyWorkOrderCreated(WorkOrder workOrder) {
        try {
            List<User> recipients = resolveRecipients();
            if (recipients.isEmpty()) {
                log.info("[WO-NOTIFICATION] Nenhum destinatário encontrado para WO={}", workOrder.getWoSapNumber());
                return;
            }

            NotificationType type = findOrCreateType(TYPE_WO_CREATED, "Work order cadastrada");

            boolean isManual = workOrder.getExternalIdWorkOrder() == null;
            String messagePt = String.format("W.O Criada - *%s*", workOrder.getWoSapNumber());
            String messageEN = String.format("W.O Created - *%s*", workOrder.getWoSapNumber());
            String subjectPt = emailSubjectPrefix + " - W.O Criada";
            String subjectEn = emailSubjectPrefix + " - W.O Created";

            List<NotificationRecipientDTO.Request> recipientRequests = new ArrayList<>();
            for (User u : recipients) {
                String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
                recipientRequests.add(NotificationRecipientDTO.Request.builder()
                        .employeeId(u.getRegistrationNumber())
                        .requiresAck(false)
                        .showActionButton(false)
                        .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                        .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                                messagePt,
                                messagePt,
                                messageEN,
                                messageEN,
                                subjectPt,
                                buildPtBody(fullName, workOrder, isManual),
                                subjectEn,
                                buildEnBody(fullName, workOrder, isManual)
                        ))
                        .build());
            }

            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.WO)
                    .contextId(workOrder.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build();

            notificationService.createAndSend(request);
            log.info("[WO-NOTIFICATION] Notificação enviada para {} destinatários | WO={}", recipients.size(), workOrder.getWoSapNumber());

        } catch (Exception e) {
            log.error("[WO-NOTIFICATION] Falha ao enviar notificação | WO={} error={}", workOrder.getWoSapNumber(), e.getMessage(), e);
        }
    }

    private String buildPtBody(String fullName, WorkOrder workOrder, boolean isManual) {
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                "Uma nova W.O foi criada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("W.O SAP", workOrder.getWoSapNumber()),
                        NotificationMessageBuilder.field("Part Number", workOrder.getPartNumber()),
                        NotificationMessageBuilder.field("Linha SMT", workOrder.getSmtLine()),
                        NotificationMessageBuilder.field("Origem", isManual ? null : "Integração SAP")
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildEnBody(String fullName, WorkOrder workOrder, boolean isManual) {
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                "A new Work Order has been created in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("SAP W.O", workOrder.getWoSapNumber()),
                        NotificationMessageBuilder.field("Part Number", workOrder.getPartNumber()),
                        NotificationMessageBuilder.field("SMT Line", workOrder.getSmtLine()),
                        NotificationMessageBuilder.field("Source", isManual ? null : "SAP integration")
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
    }

    @Transactional
    public void notifyWorkOrderCancelled(WorkOrder workOrder) {
        try {
            List<User> recipients = resolveRecipients();
            if (recipients.isEmpty()) {
                log.info("[WO-NOTIFICATION] Nenhum destinatário para WO cancelada={}", workOrder.getWoSapNumber());
                return;
            }

            NotificationType type = findOrCreateType(TYPE_WO_CANCELLED, "Ordem de Trabalho cancelada");
            String subjectPt = "W.O Cancelada";
            String messagePt = "W.O cancelada - *" + workOrder.getWoSapNumber() + "*";
            String subjectEn = "W.O Cancelled";
            String messageEn = "W.O cancelled - *" + workOrder.getWoSapNumber() + "*";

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
                                messagePt,
                                String.format("%s - %s", emailSubjectPrefix, subjectPt),
                                buildCancelledPtBody(fullName, workOrder),
                                String.format("%s - %s", emailSubjectPrefix, subjectEn),
                                buildCancelledEnBody(fullName, workOrder)
                        ))
                        .build());
            }

            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.WO)
                    .contextId(workOrder.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build();

            notificationService.createAndSend(request);
            log.info("[WO-NOTIFICATION] Cancelamento enviado para {} destinatários | WO={}", recipients.size(), workOrder.getWoSapNumber());
        } catch (Exception e) {
            log.error("[WO-NOTIFICATION] Falha ao notificar cancelamento | WO={} error={}", workOrder.getWoSapNumber(), e.getMessage(), e);
        }
    }

    private String buildCancelledPtBody(String fullName, WorkOrder workOrder) {
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                "Uma W.O foi cancelada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("W.O SAP", workOrder.getWoSapNumber()),
                        NotificationMessageBuilder.field("Part Number", workOrder.getPartNumber()),
                        NotificationMessageBuilder.field("Linha SMT", workOrder.getSmtLine())
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildCancelledEnBody(String fullName, WorkOrder workOrder) {
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                "A Work Order has been cancelled in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("SAP W.O", workOrder.getWoSapNumber()),
                        NotificationMessageBuilder.field("Part Number", workOrder.getPartNumber()),
                        NotificationMessageBuilder.field("SMT Line", workOrder.getSmtLine())
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
    }

    private List<User> resolveRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("PLANNING_PRIORITIZATION");
        List<User> adminUsers = userRepository.findAllAdminUsers();

        log.info("[WO-NOTIFICATION-DEBUG] moduleUsers={}", moduleUsers.stream().map(User::getRegistrationNumber).collect(Collectors.toList()));
        log.info("[WO-NOTIFICATION-DEBUG] adminUsers={}", adminUsers.stream().map(User::getRegistrationNumber).collect(Collectors.toList()));

        Set<String> seen = new HashSet<>();
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) {
            if (seen.add(u.getRegistrationNumber())) result.add(u);
        }
        for (User u : adminUsers) {
            if (seen.add(u.getRegistrationNumber())) result.add(u);
        }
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