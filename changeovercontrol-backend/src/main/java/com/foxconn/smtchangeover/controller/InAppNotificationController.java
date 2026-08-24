package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IInAppNotificationController;
import com.foxconn.smtchangeover.dto.InAppNotificationDTO;
import com.foxconn.smtchangeover.service.InAppNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/in-app-notifications")
@RequiredArgsConstructor
public class InAppNotificationController implements IInAppNotificationController {

    private final InAppNotificationService inAppNotificationService;

    @GetMapping("/count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Long> countUnread() {
        return ResponseEntity.ok(inAppNotificationService.countUnread(currentUser()));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<InAppNotificationDTO.Response>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        LocalDateTime startDT = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDT = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        return ResponseEntity.ok(inAppNotificationService.listNotifications(currentUser(), status, startDT, endDT, pageable));
    }

    @GetMapping("/recent-unread")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<InAppNotificationDTO.Response>> recentUnread() {
        return ResponseEntity.ok(inAppNotificationService.listRecentUnread(currentUser()));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        inAppNotificationService.markAsRead(id, currentUser());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/unread")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markAsUnread(@PathVariable Long id) {
        inAppNotificationService.markAsUnread(id, currentUser());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markAllAsRead() {
        inAppNotificationService.markAllAsRead(currentUser());
        return ResponseEntity.noContent().build();
    }

    private String currentUser() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
