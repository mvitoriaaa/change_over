package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.model.NotificationType;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.repository.FeederListRepository;
import com.foxconn.smtchangeover.repository.NotificationTypeRepository;
import com.foxconn.smtchangeover.repository.UserNotificationModuleRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeederListNotificationService {

    private static final String TYPE_FEEDER_UPDATED = "FEEDER_LIST_UPDATED";
    /** Janela de debounce: se outra atualização da mesma Feeder List chegar nesse período, cancela e reagenda. */
    private static final long DEBOUNCE_SECONDS = 5L;

    @Value("${app.frontend-url:}")
    private String frontendUrl;

    @Value("${app.email.subject-prefix}")
    private String emailSubjectPrefix;

    private final NotificationService notificationService;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final UserRepository userRepository;
    private final FeederListRepository feederListRepository;

    @Lazy
    @Autowired
    private FeederListNotificationService self;

    private final ScheduledExecutorService debounceScheduler = Executors.newSingleThreadScheduledExecutor();
    private final ConcurrentHashMap<Long, ScheduledFuture<?>> pendingTasks = new ConcurrentHashMap<>();

    /**
     * Agenda o envio da notificação com debounce por ID de Feeder List.
     * Múltiplas atualizações da mesma Feeder List dentro da janela resultam em um único envio.
     */
    public void notifyFeederListUpdated(FeederList feederList) {
        Long id = feederList.getId();
        ScheduledFuture<?> existing = pendingTasks.remove(id);
        if (existing != null) {
            existing.cancel(false);
            log.debug("[FEEDER-NOTIFICATION] Debounce reset | FeederList={}", id);
        }
        ScheduledFuture<?> future = debounceScheduler.schedule(
                () -> self.doSendFeederNotification(id),
                DEBOUNCE_SECONDS,
                TimeUnit.SECONDS
        );
        pendingTasks.put(id, future);
    }

    @Transactional
    public void doSendFeederNotification(Long feederListId) {
        pendingTasks.remove(feederListId);
        FeederList feederList = feederListRepository.findById(feederListId).orElse(null);
        if (feederList == null) {
            log.warn("[FEEDER-NOTIFICATION] FeederList {} não encontrada ao tentar enviar notificação", feederListId);
            return;
        }
        try {
            List<User> recipients = resolveRecipients();
            if (recipients.isEmpty()) return;

            NotificationType type = findOrCreateType();
            String subject = "Feeder List Atualizada";
            String message = "Feeder List atualizada - *" + feederList.getPartNumber() + "*";
            String emailSubjectPt = emailSubjectPrefix + " - Feeder List Atualizada";
            String emailSubjectEn = emailSubjectPrefix + " - Feeder List Updated";

            List<NotificationRecipientDTO.Request> recipientRequests = new ArrayList<>();
            for (User u : recipients) {
                String fullName = u.getEmployee() != null ? u.getEmployee().getFullName() : "";
                recipientRequests.add(NotificationRecipientDTO.Request.builder()
                        .employeeId(u.getRegistrationNumber())
                        .requiresAck(false)
                        .showActionButton(false)
                        .channels(List.of(NotificationChannel.PUSH_IN, NotificationChannel.EMAIL))
                        .messages(NotificationMessageBuilder.pushAndBilingualEmail(
                                subject,
                                message,
                                "TODO",
                                "TODO",
                                emailSubjectPt,
                                buildPtBody(fullName, feederList),
                                emailSubjectEn,
                                buildEnBody(fullName, feederList)
                        ))
                        .build());
            }

            notificationService.createAndSend(NotificationDTO.Request.builder()
                    .typeId(type.getId())
                    .contextType(NotificationContextType.FEEDER_LIST)
                    .contextId(feederList.getId())
                    .sendEmail(true)
                    .sendInApp(true)
                    .invalidateLinkOnOpen(false)
                    .recipients(recipientRequests)
                    .build());
            log.info("[FEEDER-NOTIFICATION] Enviado para {} destinatários | FeederList={}", recipients.size(), feederList.getId());
        } catch (Exception e) {
            log.error("[FEEDER-NOTIFICATION] Falha | FeederList={} error={}", feederList.getId(), e.getMessage(), e);
        }
    }

    private String buildPtBody(String fullName, FeederList feederList) {
        return NotificationMessageBuilder.simpleBody(
                "Olá",
                fullName,
                "Uma Feeder List foi atualizada no Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("Part Number", feederList.getPartNumber()),
                        NotificationMessageBuilder.field("Grupo", feederList.getGroup()),
                        NotificationMessageBuilder.field("Versão", feederList.getVersion())
                ),
                frontendUrl,
                "Acessar o sistema",
                LanguageRef.PT_BR
        );
    }

    private String buildEnBody(String fullName, FeederList feederList) {
        return NotificationMessageBuilder.simpleBody(
                "Hello",
                fullName,
                "A Feeder List has been updated in Change Over Control.",
                List.of(
                        NotificationMessageBuilder.field("Part Number", feederList.getPartNumber()),
                        NotificationMessageBuilder.field("Group", feederList.getGroup()),
                        NotificationMessageBuilder.field("Version", feederList.getVersion())
                ),
                frontendUrl,
                "Access the system",
                LanguageRef.EN
        );
    }

    private List<User> resolveRecipients() {
        List<User> moduleUsers = userNotificationModuleRepository.findUsersByModuleInternalValue("FEEDER_LIST");
        List<User> adminUsers = userRepository.findAllAdminUsers();
        Set<String> seen = new HashSet<>();
        List<User> result = new ArrayList<>();
        for (User u : moduleUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        for (User u : adminUsers) if (seen.add(u.getRegistrationNumber())) result.add(u);
        return result;
    }

    private NotificationType findOrCreateType() {
        return notificationTypeRepository.findByCode(TYPE_FEEDER_UPDATED)
                .orElseGet(() -> notificationTypeRepository.save(
                        NotificationType.builder()
                                .code(TYPE_FEEDER_UPDATED)
                                .description("Feeder List atualizada")
                                .defaultRetryIntervalHours(null)
                                .defaultMaxRetries(null)
                                .build()));
    }
}
