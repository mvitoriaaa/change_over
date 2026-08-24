package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.model.RecentlyCanceledWo;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.RecentlyCanceledWoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class RecentlyCanceledWoService {
    private final RecentlyCanceledWoRepository recentlyCanceledWoRepository;

    public RecentlyCanceledWoService(RecentlyCanceledWoRepository recentlyCanceledWoRepository) {
        this.recentlyCanceledWoRepository = recentlyCanceledWoRepository;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupExpiredCanceledWos() {
        log.info("Starting cleanup of expired canceled WOs...");
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        recentlyCanceledWoRepository.deleteByCanceledAtBefore(cutoff);
        log.info("Cleaning complete.");
    }

    @Transactional
    public void recordCancellation(WorkOrder canceledWo) {
        if (canceledWo == null || canceledWo.getId() == null) {
            throw new IllegalArgumentException("Valid WorkOrder is required to register cancellation.");
        }

        recentlyCanceledWoRepository.save(
                RecentlyCanceledWo
                        .builder()
                        .workOrder(canceledWo)
                        .build()
        );
    }
}