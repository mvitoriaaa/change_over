package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.INotificationCleanupController;
import com.foxconn.smtchangeover.dto.NotificationCleanupLogDTO;
import com.foxconn.smtchangeover.dto.PageDTO;
import com.foxconn.smtchangeover.model.NotificationCleanupLog;
import com.foxconn.smtchangeover.repository.NotificationCleanupLogRepository;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notification-cleanup")
@RequiredArgsConstructor
class NotificationCleanupController implements INotificationCleanupController {

    private final NotificationCleanupLogRepository cleanupLogRepository;

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/logs")
    public ResponseEntity<PageDTO<NotificationCleanupLogDTO.Response>> getLogs(@ParameterObject Pageable pageable) {
        PageDTO<NotificationCleanupLogDTO.Response> page = PageDTO.from(cleanupLogRepository
                .findAllByOrderByExecutedAtDesc(pageable)
                .map(this::toDto));
        return ResponseEntity.ok(page);
    }

    private NotificationCleanupLogDTO.Response toDto(NotificationCleanupLog log) {
        return NotificationCleanupLogDTO.Response.builder()
                .id(log.getId())
                .executedAt(log.getExecutedAt())
                .cutoffDate(log.getCutoffDate())
                .retentionDays(log.getRetentionDays())
                .batchSize(log.getBatchSize())
                .removedCount(log.getRemovedCount())
                .status(log.getStatus())
                .errorMessage(log.getErrorMessage())
                .build();
    }
}
