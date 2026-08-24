package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IWahaMonitorController;
import com.foxconn.smtchangeover.dto.WahaMonitorDTO;
import com.foxconn.smtchangeover.enums.ChecklistAlertQueueStatus;
import com.foxconn.smtchangeover.model.ChecklistAlertQueue;
import com.foxconn.smtchangeover.model.ChecklistAlertSendLog;
import com.foxconn.smtchangeover.enums.ChecklistAlertSendStatus;
import com.foxconn.smtchangeover.repository.ChecklistAlertQueueRepository;
import com.foxconn.smtchangeover.repository.ChecklistAlertSendLogRepository;
import com.foxconn.smtchangeover.service.ChecklistAlertService;
import com.foxconn.smtchangeover.service.WahaCircuitBreakerService;
import com.foxconn.smtchangeover.service.WahaMonitorSseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@RestController
@RequiredArgsConstructor
public class WahaMonitorController implements IWahaMonitorController {

    private final ChecklistAlertService checklistAlertService;
    private final WahaCircuitBreakerService circuitBreaker;
    private final ChecklistAlertSendLogRepository sendLogRepository;
    private final ChecklistAlertQueueRepository queueRepository;
    private final WahaMonitorSseService sseService;

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<WahaMonitorDTO.Stats> getStats() {
        long dailySent = checklistAlertService.countDailySends();
        long pending = countPendingQueue();
        boolean cbOpen = circuitBreaker.isSuspended();
        ZoneId manaus = ZoneId.of("America/Manaus");
        LocalDateTime hourStart = LocalDateTime.now(manaus).truncatedTo(ChronoUnit.HOURS);
        long hourlySent = sendLogRepository.countDailySends(hourStart, hourStart.plusHours(1));
        WahaMonitorDTO.Stats stats = WahaMonitorDTO.Stats.builder()
                .dailySentCount(dailySent)
                .dailySendLimit(circuitBreaker.getSuspensionThreshold())
                .pendingQueueCount(pending)
                .dailyLimitReached(dailySent >= circuitBreaker.getSuspensionThreshold())
                .circuitBreakerOpen(cbOpen)
                .circuitBreakerOpenedAt(circuitBreaker.getOpenedAt())
                .alertThreshold(circuitBreaker.getAlertThreshold())
                .suspensionThreshold(circuitBreaker.getSuspensionThreshold())
                .maxPerHour(circuitBreaker.getMaxPerHour())
                .hourlySentCount(hourlySent)
                .build();
        return ResponseEntity.ok(stats);
    }

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Page<WahaMonitorDTO.AlertLog>> getLogs(Pageable pageable) {
        return ResponseEntity.ok(sendLogRepository.findAllByOrderBySentAtDesc(pageable).map(this::toLogDTO));
    }

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<List<WahaMonitorDTO.AlertQueue>> getPendingQueue() {
        List<ChecklistAlertQueue> pending = queueRepository.findAll().stream()
                .filter(q -> q.getStatus() == ChecklistAlertQueueStatus.PENDING)
                .toList();
        return ResponseEntity.ok(pending.stream().map(this::toQueueDTO).toList());
    }

    private WahaMonitorDTO.AlertLog toLogDTO(ChecklistAlertSendLog l) {
        return WahaMonitorDTO.AlertLog.builder()
                .id(l.getId())
                .checklistOperationId(l.getChecklistOperationId())
                .smtLineName(l.getSmtLineName())
                .partNumber(l.getPartNumber())
                .whatsappGroupId(l.getWhatsappGroupId())
                .message(l.getMessage())
                .templateNumber(l.getTemplateNumber())
                .delayedItemNumbers(l.getDelayedItemNumbers())
                .overallDelayMinutes(l.getOverallDelayMinutes())
                .status(l.getStatus())
                .sentAt(l.getSentAt())
                .errorMessage(l.getErrorMessage())
                .flowId(l.getFlowId())
                .build();
    }

    private WahaMonitorDTO.AlertQueue toQueueDTO(ChecklistAlertQueue q) {
        return WahaMonitorDTO.AlertQueue.builder()
                .id(q.getId())
                .checklistOperationId(q.getChecklistOperationId())
                .scheduledSendAt(q.getScheduledSendAt())
                .status(q.getStatus())
                .createdAt(q.getCreatedAt())
                .build();
    }

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<List<WahaMonitorDTO.HourlyStat>> getHourlyStats() {
        ZoneId manaus = ZoneId.of("America/Manaus");
        LocalDateTime startOfDay = LocalDate.now(manaus).atStartOfDay(manaus).toLocalDateTime();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        int currentHour = LocalDateTime.now(manaus).getHour();

        List<com.foxconn.smtchangeover.model.ChecklistAlertSendLog> logs =
                sendLogRepository.findDailySent(startOfDay, endOfDay);

        Map<Integer, Long> countByHour = logs.stream()
                .collect(Collectors.groupingBy(
                        l -> l.getSentAt().getHour(),
                        Collectors.counting()));

        List<WahaMonitorDTO.HourlyStat> result = IntStream.rangeClosed(0, currentHour)
                .mapToObj(h -> WahaMonitorDTO.HourlyStat.builder()
                        .hour(h)
                        .count(countByHour.getOrDefault(h, 0L))
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public SseEmitter streamEvents() {
        return sseService.subscribe();
    }

    private long countPendingQueue() {
        return queueRepository.findAll().stream()
                .filter(q -> q.getStatus() == ChecklistAlertQueueStatus.PENDING)
                .count();
    }
}
