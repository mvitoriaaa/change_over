package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.INotificationController;
import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.NotificationTypeDTO;
import com.foxconn.smtchangeover.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
@Slf4j
public class NotificationController implements INotificationController {

    private final NotificationService notificationService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping("/types")
    public ResponseEntity<List<NotificationTypeDTO.Response>> getAllTypes() {
        return ResponseEntity.ok(notificationService.getAllNotificationTypes());
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping
    public ResponseEntity<Page<NotificationDTO.Response>> getAllNotifications(Pageable pageable) {
        return ResponseEntity.ok(notificationService.getAllNotifications(pageable));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping("/{id}")
    public ResponseEntity<NotificationDTO.ResponseWithRecipients> getNotificationById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getNotificationById(id));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping("/recipients/pending-retries")
    public ResponseEntity<List<NotificationRecipientDTO.Response>> getPendingRetries() {
        return ResponseEntity.ok(notificationService.getPendingRetries());
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @DeleteMapping("/recipients/{recipientId}/cancel")
    public ResponseEntity<Void> cancelRecipientRetry(@PathVariable Long recipientId) {
        notificationService.cancelRecipientRetry(recipientId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("permitAll()")
    @GetMapping("/action/{token}")
    public ResponseEntity<Void> validateActionLink(@PathVariable String token) {
        String redirectUrl = notificationService.validateActionLink(token);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(redirectUrl))
                .build();
    }
}