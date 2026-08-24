package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.InAppNotificationDTO;
import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.NotificationTypeDTO;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.enums.NotificationDeliveryStatus;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.mapper.NotificationMapper;
import com.foxconn.smtchangeover.mapper.NotificationRecipientMapper;
import com.foxconn.smtchangeover.mapper.NotificationTypeMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final NotificationRepository notificationRepository;
    private final NotificationTypeRepository notificationTypeRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final NotificationRecipientMessageRepository recipientMessageRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final ActionLinkRepository actionLinkRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;
    private final NotificationTypeMapper notificationTypeMapper;
    private final NotificationRecipientMapper recipientMapper;
    private final MailService mailService;
    private final WhatsAppNotificationService whatsAppNotificationService;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // -------------------------------------------------------------------------
    // Notification Types
    // -------------------------------------------------------------------------

    public NotificationTypeDTO.Response createNotificationType(NotificationTypeDTO.Request request) {
        NotificationType type = notificationTypeMapper.toEntity(request);
        return notificationTypeMapper.toResponseDTO(notificationTypeRepository.save(type));
    }

    public List<NotificationTypeDTO.Response> getAllNotificationTypes() {
        return notificationTypeRepository.findAll()
                .stream()
                .map(notificationTypeMapper::toResponseDTO)
                .toList();
    }

    public NotificationTypeDTO.Response getNotificationTypeById(Long id) {
        return notificationTypeMapper.toResponseDTO(findTypeById(id));
    }

    public NotificationTypeDTO.Response updateNotificationType(Long id, NotificationTypeDTO.Request request) {
        NotificationType type = findTypeById(id);
        notificationTypeMapper.updateEntityFromDto(request, type);
        return notificationTypeMapper.toResponseDTO(notificationTypeRepository.save(type));
    }

    public void deleteNotificationType(Long id) {
        notificationTypeRepository.delete(findTypeById(id));
    }

    // -------------------------------------------------------------------------
    // Notifications
    // -------------------------------------------------------------------------

    @Transactional
    public void createAndSend(NotificationDTO.Request request) {
        if (!request.isSendEmail() && !request.isSendInApp()) {
            throw new IllegalArgumentException("At least one channel must be enabled: sendEmail or sendWhatsapp");
        }

        log.info("[NOTIFICATION] Creating notification | type={} context={}/{} recipients={}",
                request.getTypeId(),
                request.getContextType(),
                request.getContextId(),
                request.getRecipients() != null ? request.getRecipients().size() : 0);

        NotificationType type = findTypeById(request.getTypeId());

        Notification notification = notificationMapper.toEntity(request);
        notification.setType(type);

        if (request.getTriggeredByEmployeeId() != null) {
            userRepository.findById(request.getTriggeredByEmployeeId()).ifPresent(notification::setTriggeredByEmployee);
        }

        notification = notificationRepository.save(notification);

        List<NotificationRecipient> recipients = new ArrayList<>();
        if (request.getRecipients() != null) {
            for (var recipientRequest : request.getRecipients()) {
                NotificationRecipient recipient = recipientMapper.toEntity(recipientRequest);

                User employee = userRepository.findById(recipientRequest.getEmployeeId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "User not found: " + recipientRequest.getEmployeeId()));
                recipient.setEmployee(employee);
                recipient.setNotification(notification);
                recipient.setStatus(NotificationRecipientStatus.PENDING);
                recipient.setRetryCount(0);
                recipient = recipientRepository.save(recipient);

                if (recipientRequest.getMessages() != null && !recipientRequest.getMessages().isEmpty()) {
                    final NotificationRecipient savedRecipient = recipient;
                    List<NotificationRecipientMessage> messages = recipientRequest.getMessages().stream()
                            .map(m -> NotificationRecipientMessage.builder()
                                    .channel(m.getChannel())
                                    .languageCode(m.getLanguageCode())
                                    .subject(m.getSubject())
                                    .message(m.getMessage())
                                    .notificationRecipient(savedRecipient)
                                    .build())
                            .collect(Collectors.toCollection(ArrayList::new));
                    recipientMessageRepository.saveAll(messages);
                    recipient.setMessages(messages);
                }

                List<NotificationChannel> channels = resolveChannels(recipientRequest.getChannels());
                sendToRecipient(recipient, notification, channels, recipientRequest.isShowActionButton());
                recipients.add(recipient);
            }
        }

        notification.getRecipients().addAll(recipients);
        log.info("[NOTIFICATION] Notification {} fully processed | {} recipient(s) dispatched", notification.getId(), recipients.size());
        notificationMapper.toResponseWithRecipientsDTO(notification);
    }

    public Page<NotificationDTO.Response> getAllNotifications(Pageable pageable) {
        return notificationRepository.findAll(pageable)
                .map(notificationMapper::toResponseDTO);
    }

    public NotificationDTO.ResponseWithRecipients getNotificationById(Long id) {
        Notification notification = notificationRepository.findByIdWithRecipients(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        return notificationMapper.toResponseWithRecipientsDTO(notification);
    }

    public void deleteNotification(Long id) {
        notificationRepository.delete(
                notificationRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id)));
    }

    public List<NotificationRecipientDTO.Response> getPendingRetries() {
        return recipientRepository
                .findPendingRetries(NotificationRecipientStatus.SENT, LocalDateTime.now(MANAUS_ZONE))
                .stream()
                .map(recipientMapper::toResponseDTO)
                .toList();
    }

    @Transactional
    public void cancelRecipientRetry(Long recipientId) {
        NotificationRecipient recipient = recipientRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationRecipient not found: " + recipientId));
        recipient.setStatus(NotificationRecipientStatus.CANCELLED);
        recipient.setNextRetryAt(null);
        recipientRepository.save(recipient);
        log.info("[NOTIFICATION] Retry cancelled | recipientId={} employee={}", recipientId, recipient.getEmployee().getRegistrationNumber());
    }

    // -------------------------------------------------------------------------
    // Action Link validation
    // -------------------------------------------------------------------------

    @Transactional
    public String validateActionLink(String token) {
        ActionLink actionLink = actionLinkRepository.findByToken(token)
                .orElse(null);

        if (actionLink == null) {
            log.warn("[ACTION-LINK] Token not found | token={}", token);
            return frontendUrl + "/invalid-link?context=notification";
        }
        if (actionLink.isExpired()) {
            log.warn("[ACTION-LINK] Token expired | token={} expiredAt={}", token, actionLink.getExpiresAt());
            return frontendUrl + "/invalid-link?context=notification";
        }
        if (actionLink.isUsed()) {
            log.warn("[ACTION-LINK] Token already used | token={} usedAt={}", token, actionLink.getUsedAt());
            return frontendUrl + "/invalid-link?context=notification";
        }

        boolean invalidateOnOpen = actionLink.getRecipient().getNotification().isInvalidateLinkOnOpen();
        if (invalidateOnOpen) {
            actionLink.setUsedAt(LocalDateTime.now());
            actionLinkRepository.save(actionLink);
        }

        NotificationRecipient recipient = actionLink.getRecipient();
        recipient.setStatus(NotificationRecipientStatus.ACKNOWLEDGED);
        recipient.setResponseAt(LocalDateTime.now());
        recipient.setNextRetryAt(null);
        recipientRepository.save(recipient);

        log.info("[ACTION-LINK] Token acknowledged | token={} recipientId={} employee={}",
                token, recipient.getId(), recipient.getEmployee().getRegistrationNumber());

        String actionUrlTemplate = recipient.getNotification().getActionUrlTemplate();
        if (actionUrlTemplate == null || actionUrlTemplate.isBlank()) {
            return frontendUrl;
        }
        return actionUrlTemplate;
    }

    // -------------------------------------------------------------------------
    // Internal send logic (also used by scheduler)
    // -------------------------------------------------------------------------

    @Transactional
    public void sendToRecipient(NotificationRecipient recipient, Notification notification, List<NotificationChannel> channels) {
        // Scheduler retry path: derive showActionButton from requiresAck
        sendToRecipient(recipient, notification, channels, recipient.isRequiresAck());
    }

    @Transactional
    public void sendToRecipient(NotificationRecipient recipient, Notification notification, List<NotificationChannel> channels, boolean showActionButton) {
        log.info("Dispatching notification | recipientId={} employee={} role={} retryCount={} channels={} context={}/{}",
                recipient.getId(),
                recipient.getEmployee().getRegistrationNumber(),
                recipient.getRole(),
                recipient.getRetryCount(),
                channels,
                notification.getContextType(),
                notification.getContextId());

        // Compute the next retry window: now(Manaus) + retryIntervalHours.
        // Also used as action-link expiry so the link stays valid until the scheduler fires again.
        LocalDateTime nextRetryAt = computeNextRetryAt(recipient, notification);

        // Resolve or create action link BEFORE sending so the URL can be embedded in the message body.
        // On retry: reuse the existing unused link (just extend expiresAt). Only create a new one if none exists.
        String actionUrl = null;
        if (showActionButton
                && notification.getActionUrlTemplate() != null
                && !notification.getActionUrlTemplate().isBlank()) {
            ActionLink actionLink = actionLinkRepository
                    .findFirstByRecipientIdAndUsedAtIsNull(recipient.getId())
                    .map(existing -> {
                        existing.setExpiresAt(nextRetryAt);
                        log.debug("[NOTIFICATION] Action link extended | recipientId={} token={} newExpiresAt={}",
                                recipient.getId(), existing.getToken(), nextRetryAt);
                        return actionLinkRepository.save(existing);
                    })
                    .orElseGet(() -> {
                        ActionLink created = ActionLink.builder()
                                .recipient(recipient)
                                .token(UUID.randomUUID().toString())
                                .contextType(notification.getContextType())
                                .contextId(notification.getContextId())
                                .expiresAt(nextRetryAt)
                                .build();
                        ActionLink saved = actionLinkRepository.save(created);
                        log.info("[NOTIFICATION] Action link created | recipientId={} token={} expiresAt={}",
                                recipient.getId(), saved.getToken(), nextRetryAt);
                        return saved;
                    });
            actionUrl = baseUrl + "/api/notification/action/" + actionLink.getToken();
        } else {
            log.debug("[NOTIFICATION] No action link generated | recipientId={} requiresAck={} hasTemplate={}",
                    recipient.getId(), recipient.isRequiresAck(), notification.getActionUrlTemplate() != null);
        }

        List<NotificationChannel> effectiveChannels = channels.stream()
                .filter(c -> c != NotificationChannel.EMAIL || notification.isSendEmail())
                .filter(c -> c != NotificationChannel.PUSH_IN || notification.isSendInApp())
                .toList();

        int successCount = 0;
        for (NotificationChannel channel : effectiveChannels) {
            NotificationDelivey delivery = NotificationDelivey.builder()
                    .recipient(recipient)
                    .channel(channel)
                    .status(NotificationDeliveryStatus.PENDING)
                    .build();
            try {
                if (channel.equals(NotificationChannel.EMAIL)) sendEmail(recipient, actionUrl, showActionButton);
                if (channel.equals(NotificationChannel.PUSH_IN)) sendMessage(recipient, actionUrl, showActionButton);

                delivery.setStatus(NotificationDeliveryStatus.SENT);
                delivery.setSentAt(LocalDateTime.now(MANAUS_ZONE));
                successCount++;
                log.info("[NOTIFICATION] Channel {} sent successfully | recipientId={}", channel, recipient.getId());
            } catch (Exception e) {
                log.error("[NOTIFICATION] Channel {} failed | recipientId={} error={}", channel, recipient.getId(), e.getMessage(), e);
                delivery.setStatus(NotificationDeliveryStatus.FAILED);
            }
            deliveryRepository.save(delivery);
        }

        if (successCount == 0) {
            log.warn("[NOTIFICATION] All {} channel(s) failed for recipientId={} employee={} — will retry at {}",
                    effectiveChannels.size(), recipient.getId(),
                    recipient.getEmployee().getRegistrationNumber(), nextRetryAt);
        }

        recipient.setLastSentAt(LocalDateTime.now(MANAUS_ZONE));
        recipient.setRetryCount(recipient.getRetryCount() + 1);
        recipient.setStatus(NotificationRecipientStatus.SENT);
        // Observers (requiresAck = false) are sent once — no retry window.
        recipient.setNextRetryAt(recipient.isRequiresAck() ? nextRetryAt : null);

        recipientRepository.save(recipient);
        log.info("[NOTIFICATION] Recipient {} updated | status=SENT retryCount={} nextRetryAt={}",
                recipient.getId(), recipient.getRetryCount(), recipient.getNextRetryAt());
    }

    // -------------------------------------------------------------------------
    // Channel implementations
    // -------------------------------------------------------------------------

    private void sendEmail(NotificationRecipient recipient, String actionUrl, boolean showActionButton) {
        String email = recipient.getEmployee().getEmployee().getCorporateEmail();

        MailLangContentDTO ptContent = getMessageByChannelAndLang(recipient, NotificationChannel.EMAIL, "pt-BR")
                .map(m -> new MailLangContentDTO(m.getSubject(), buildEmailBodyHtml(m.getMessage(), actionUrl, showActionButton, "pt"), null))
                .orElse(null);

        MailLangContentDTO enContent = getMessageByChannelAndLang(recipient, NotificationChannel.EMAIL, "en")
                .map(m -> new MailLangContentDTO(m.getSubject(), buildEmailBodyHtml(m.getMessage(), actionUrl, showActionButton, "en"), null))
                .orElse(null);

        if (ptContent == null && enContent == null) {
            log.warn("[EMAIL] No message content for recipientId={}, skipping email", recipient.getId());
            return;
        }

        String subject = ptContent != null ? ptContent.getSubject() : enContent.getSubject();
        log.info("[EMAIL] Sending to {} | subject='{}' hasPt={} hasEn={}", email, subject, ptContent != null, enContent != null);
        mailService.sendTemplateEmail(email, subject, ptContent, enContent, Optional.empty());
        log.info("[EMAIL] Sent successfully to {} | recipientId={}", email, recipient.getId());
    }

    private void sendMessage(NotificationRecipient recipient, String actionUrl, boolean showActionButton) {
        String registrationNumber = recipient.getEmployee().getRegistrationNumber();

        NotificationRecipientMessage msg =
                getMessageByChannelAndLang(recipient, NotificationChannel.PUSH_IN, "pt-BR")
                        .orElseGet(() -> getMessageByChannelAndLang(recipient, NotificationChannel.PUSH_IN, "pt-BR")
                                .orElse(null));

        NotificationRecipientMessage msgEn =
                getMessageByChannelAndLang(recipient, NotificationChannel.PUSH_IN, "en")
                        .orElseGet(() -> getMessageByChannelAndLang(recipient, NotificationChannel.PUSH_IN, "en")
                                .orElse(null));

        if (msg == null || msg.getMessage().isBlank()) {
            log.warn("[PUSH_IN] No 'pt-BR' message content for recipientId={}, skipping push", recipient.getId());
            return;
        }

        if (msgEn == null || msgEn.getMessage().isBlank()) {
            log.warn("[PUSH_IN] No 'en' message content for recipientId={}, skipping push", recipient.getId());
            return;
        }

        InAppNotificationDTO.PushPayload payload = InAppNotificationDTO.PushPayload.builder()
                .recipientId(recipient.getId())
                .contextType(recipient.getNotification().getContextType())
                .contextId(recipient.getNotification().getContextId())
                .subject(msg.getSubject())
                .message(msg.getMessage())
                .subjectEn(msgEn.getSubject())
                .messageEn(msgEn.getMessage())
                .createdAt(LocalDateTime.now(MANAUS_ZONE))
                .build();

        messagingTemplate.convertAndSendToUser(registrationNumber, "/queue/notifications", payload);
        log.info("[PUSH_IN] WebSocket notification sent | user={} recipientId={}", registrationNumber, recipient.getId());
    }

    private java.util.Optional<NotificationRecipientMessage> getMessageByChannelAndLang(
            NotificationRecipient recipient, NotificationChannel channel, String languageCode) {
        if (recipient.getMessages() == null) return java.util.Optional.empty();
        return recipient.getMessages().stream()
                .filter(m -> m.getChannel() == channel && languageCode.equals(m.getLanguageCode()))
                .findFirst();
    }

    /**
     * Wraps pre-built HTML content (provided by the feature service via messagePt/messageEn)
     * with the standard email structure: greeting + content + optional action button.
     *
     * @param contentHtml     pre-built HTML block (intro + data fields) from the feature service
     * @param actionUrl       resolved action link URL, or null if not applicable
     * @param showActionButton whether to render the action button
     * @param lang            "pt" or "en"
     */
    private String buildEmailBodyHtml(String contentHtml,
                                      String actionUrl, boolean showActionButton, String lang) {
        boolean isPt = !"en".equalsIgnoreCase(lang);

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family: Arial, sans-serif; color: #444444; line-height: 1.7;\">");

        html.append(contentHtml);

        if (showActionButton && actionUrl != null) {
            String ctaText     = isPt ? "Acessar Checklist" : "Access Checklist";
            String ctaDesc     = isPt ? "Para visualizar o formulário, clique no botão abaixo:"
                                      : "To view the form, click the button below:";
            String fallbackMsg = isPt ? "Caso o botão não funcione, copie e cole o endereço abaixo no seu navegador:"
                                      : "If the button does not work, copy and paste the address below into your browser:";

            html.append("<p style=\"margin: 0 0 12px 0;\">").append(ctaDesc).append("</p>");
            html.append("<div style=\"text-align: center; margin-bottom: 16px;\">")
                    .append("<a href=\"").append(actionUrl).append("\"")
                    .append(" style=\"background-color: #1976d2; color: white; padding: 12px 28px;")
                    .append(" text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;\">")
                    .append(ctaText)
                    .append("</a>")
                    .append("</div>");
            html.append("<p style=\"margin: 0; font-size: 11px; color: #999999;\">")
                    .append(fallbackMsg).append("<br/>")
                    .append("<span style=\"word-break: break-all;\">").append(actionUrl).append("</span>")
                    .append("</p>");
            html.append("<p style=\"margin: 12px 0 0 0;\"> ")
                    .append(isPt?"Obrigado, Change Over Control":"Thank you, Change Over Control.")
                    .append("</p>");
        }

        html.append("</div>");
        return html.toString();
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Returns {@code now(Manaus) + retryIntervalHours} as the next retry timestamp.
     * The cron runs every 60 minutes, so the actual retry occurs within at most 1 h
     * after this value is reached.
     *
     * <p>Retry interval precedence:
     * <ol>
     *   <li>{@code NotificationRecipient.retryIntervalHours} (per-recipient override)</li>
     *   <li>{@code NotificationType.defaultRetryIntervalHours}</li>
     *   <li>Hardcoded fallback: 24 h</li>
     * </ol>
     */
    LocalDateTime computeNextRetryAt(NotificationRecipient recipient, Notification notification) {
        int hours = resolveRetryHours(recipient, notification);
        return LocalDateTime.now(MANAUS_ZONE).plusHours(hours);
    }

    public int resolveRetryHours(NotificationRecipient recipient, Notification notification) {
        if (recipient.getRetryIntervalHours() != null) return recipient.getRetryIntervalHours();
        if (notification.getType().getDefaultRetryIntervalHours() != null)
            return notification.getType().getDefaultRetryIntervalHours();
        return 24;
    }

    private List<NotificationChannel> resolveChannels(List<NotificationChannel> channels) {
        if (channels == null || channels.isEmpty()) return List.of(NotificationChannel.EMAIL);
        return channels;
    }

    public List<NotificationChannel> resolveChannelsFromDeliveries(Long recipientId) {
        return deliveryRepository.findByRecipientId(recipientId)
                .stream()
                .map(NotificationDelivey::getChannel)
                .distinct()
                .toList();
    }

    private NotificationType findTypeById(Long id) {
        return notificationTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationType not found: " + id));
    }
}
