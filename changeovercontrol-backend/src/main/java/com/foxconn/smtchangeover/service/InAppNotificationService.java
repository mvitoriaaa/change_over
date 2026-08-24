package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.InAppNotificationDTO;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.model.Notification;
import com.foxconn.smtchangeover.model.NotificationRecipient;
import com.foxconn.smtchangeover.model.NotificationRecipientMessage;
import com.foxconn.smtchangeover.repository.NotificationRecipientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InAppNotificationService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    private final NotificationRecipientRepository recipientRepository;

    public long countUnread(String registrationNumber) {
        return recipientRepository.countUnreadInApp(registrationNumber);
    }

    @Transactional(readOnly = true)
    public Page<InAppNotificationDTO.Response> listNotifications(
            String registrationNumber, String status, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        List<NotificationRecipient> all = recipientRepository.findInAppByEmployee(registrationNumber);

        List<NotificationRecipient> filtered = all.stream()
                .filter(r -> {
                    if ("READ".equals(status)) return r.getReadAt() != null;
                    if ("UNREAD".equals(status)) return r.getReadAt() == null;
                    return true;
                })
                .filter(r -> startDate == null || !r.getCreatedAt().isBefore(startDate))
                .filter(r -> endDate == null || !r.getCreatedAt().isAfter(endDate))
                .toList();

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<NotificationRecipient> slice = (start >= filtered.size()) ? List.of() : filtered.subList(start, end);

        List<InAppNotificationDTO.Response> dtos = slice.stream().map(this::toDto).toList();
        return new PageImpl<>(dtos, pageable, filtered.size());
    }

    @Transactional(readOnly = true)
    public List<InAppNotificationDTO.Response> listRecentUnread(String registrationNumber) {
        return recipientRepository
                .findRecentUnreadInApp(registrationNumber, PageRequest.of(0, 5))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void markAsRead(Long recipientId, String registrationNumber) {
        NotificationRecipient recipient = findAndVerify(recipientId, registrationNumber);
        if (recipient.getReadAt() == null) {
            recipient.setReadAt(LocalDateTime.now(MANAUS_ZONE));
            recipientRepository.save(recipient);
            log.debug("[IN-APP] Marked as read | recipientId={} user={}", recipientId, registrationNumber);
        }
    }

    @Transactional
    public void markAsUnread(Long recipientId, String registrationNumber) {
        NotificationRecipient recipient = findAndVerify(recipientId, registrationNumber);
        if (recipient.getReadAt() != null) {
            recipient.setReadAt(null);
            recipientRepository.save(recipient);
            log.debug("[IN-APP] Marked as unread | recipientId={} user={}", recipientId, registrationNumber);
        }
    }

    @Transactional
    public int markAllAsRead(String registrationNumber) {
        int updated = recipientRepository.markAllInAppAsRead(registrationNumber, LocalDateTime.now(MANAUS_ZONE));
        log.debug("[IN-APP] Marked all as read | user={} count={}", registrationNumber, updated);
        return updated;
    }

    private NotificationRecipient findAndVerify(Long recipientId, String registrationNumber) {
        NotificationRecipient recipient = recipientRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("NotificationRecipient not found: " + recipientId));
        if (!registrationNumber.equals(recipient.getEmployee().getRegistrationNumber())) {
            throw new AccessDeniedException("Você não tem permissão para acessar esta notificação");
        }
        return recipient;
    }

    private InAppNotificationDTO.Response toDto(NotificationRecipient r) {
        Notification n = r.getNotification();

        NotificationRecipientMessage msg = r.getMessages().stream()
                .filter(m -> m.getChannel() == NotificationChannel.PUSH_IN && "pt-BR".equals(m.getLanguageCode()))
                .findFirst()
                .orElseGet(() -> r.getMessages().stream()
                        .filter(m -> m.getChannel() == NotificationChannel.PUSH_IN)
                        .findFirst()
                        .orElse(null));

        NotificationRecipientMessage msgEn = r.getMessages().stream()
                .filter(m -> m.getChannel() == NotificationChannel.PUSH_IN && "en".equals(m.getLanguageCode()))
                .findFirst()
                .orElseGet(() -> r.getMessages().stream()
                        .filter(m -> m.getChannel() == NotificationChannel.PUSH_IN)
                        .findFirst()
                        .orElse(null));

        return InAppNotificationDTO.Response.builder()
                .recipientId(r.getId())
                .notificationId(n.getId())
                .contextType(n.getContextType())
                .contextId(n.getContextId())
                .subject(msg != null ? msg.getSubject() : "")
                .message(msg != null ? msg.getMessage() : "")
                .subjectEn(msgEn != null ? msgEn.getSubject() : "")
                .messageEn(msgEn != null ? msgEn.getMessage() : "")
                .readAt(r.getReadAt())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
