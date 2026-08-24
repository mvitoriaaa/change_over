package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.NotificationType;
import com.foxconn.smtchangeover.model.TrItem;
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
public class TrItemNotificationService {

    private static final String TYPE_TR_STARTED = "TR_ITEM_STARTED";
    private static final String TYPE_TR_DELIVERED = "TR_ITEM_DELIVERED";

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notifyTrItemStarted(TrItem trItem) {
        String ref = trItem.getWorkOrder() != null && trItem.getWorkOrder().getPartNumber() != null
                ? trItem.getWorkOrder().getPartNumber()
                : trItem.getWorkOrder() != null ? trItem.getWorkOrder().getWoSapNumber() : trItem.getTrNumber();
        String message = "Separação iniciada - *" + ref + "*";
        sendNotification(trItem, TYPE_TR_STARTED, "Separação Iniciada", "Separation Started", message, false);
    }

    @Transactional
    public void notifyTrItemDelivered(TrItem trItem) {
        String ref2 = trItem.getWorkOrder() != null && trItem.getWorkOrder().getPartNumber() != null
                ? trItem.getWorkOrder().getPartNumber()
                : trItem.getWorkOrder() != null ? trItem.getWorkOrder().getWoSapNumber() : trItem.getTrNumber();
        String message = "Separação concluída - *" + ref2 + "*";
        sendNotification(trItem, TYPE_TR_DELIVERED, "Separação Concluída", "Separation Completed", message, true);
    }

    private void sendNotification(TrItem trItem,
                                  String typeCode,
                                  String subjectPt,
                                  String subjectEn,
                                  String message,
                                  boolean delivered) {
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
                                String.format("%s - %s", emailSubjectPrefix,subjectPt),
                                buildPtBody(fullName, trItem, delivered),
                                String.format("%s - %s", emailSubjectPrefix,subjectEn),
                                buildEnBody(fullName, trItem, delivered)
                        ))
                        .build());
            }

            NotificationDTO.Request request = NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.WF)
                    .contextId(trItem.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build();

            notificationService.createAndSend(request);
            log.info("[TRITEM-NOTIFICATION] {} enviado para {} destinatários | TrItem={}", typeCode, recipients.size(), trItem.getId());
        } catch (Exception e) {
            log.error("[TRITEM-NOTIFICATION] Falha | TrItem={} error={}", trItem.getId(), e.getMessage(), e);
        }
    }

    private String buildPtBody(String fullName, TrItem trItem, boolean delivered) {
        WorkOrder wo = trItem.getWorkOrder();
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                delivered ? "Uma separação foi concluída no Change Over Control."
                        : "Uma separação foi iniciada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("TR", trItem.getTrNumber()),
                        NotificationMessageBuilder.field("W.O", wo != null ? wo.getWoNumber() : null),
                        NotificationMessageBuilder.field("W.O SAP", wo != null ? wo.getWoSapNumber() : null),
                        NotificationMessageBuilder.field("Part Number", wo != null ? wo.getPartNumber() : null),
                        NotificationMessageBuilder.field("Linha SMT", wo != null ? wo.getSmtLine() : null),
                        NotificationMessageBuilder.field("Percentual de separação", trItem.getPercentageSeparation() + "%"),
                        NotificationMessageBuilder.field("Percentual de entrega", trItem.getDeliveryPercentage() + "%")
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildEnBody(String fullName, TrItem trItem, boolean delivered) {
        WorkOrder wo = trItem.getWorkOrder();
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                delivered ? "A separation has been completed in Change Over Control."
                        : "A separation has been started in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("TR", trItem.getTrNumber()),
                        NotificationMessageBuilder.field("W.O", wo != null ? wo.getWoNumber() : null),
                        NotificationMessageBuilder.field("SAP W.O", wo != null ? wo.getWoSapNumber() : null),
                        NotificationMessageBuilder.field("Part Number", wo != null ? wo.getPartNumber() : null),
                        NotificationMessageBuilder.field("SMT Line", wo != null ? wo.getSmtLine() : null),
                        NotificationMessageBuilder.field("Separation percentage", trItem.getPercentageSeparation() + "%"),
                        NotificationMessageBuilder.field("Delivery percentage", trItem.getDeliveryPercentage() + "%")
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
    }

    private List<User> resolveRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("WAREHOUSE");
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
