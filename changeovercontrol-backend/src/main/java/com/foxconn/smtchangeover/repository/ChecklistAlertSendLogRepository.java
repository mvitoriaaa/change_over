package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistAlertSendLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChecklistAlertSendLogRepository extends JpaRepository<ChecklistAlertSendLog, Long> {

    @Query("SELECT COUNT(l) FROM ChecklistAlertSendLog l WHERE l.status = 'SENT' AND l.sentAt >= :startOfDay AND l.sentAt < :endOfDay")
    long countDailySends(@Param("startOfDay") LocalDateTime startOfDay, @Param("endOfDay") LocalDateTime endOfDay);

    @Query("SELECT l FROM ChecklistAlertSendLog l WHERE l.status = 'SENT' ORDER BY l.sentAt DESC")
    List<ChecklistAlertSendLog> findLastSent(Pageable pageable);

    @Query("SELECT l FROM ChecklistAlertSendLog l WHERE l.status = 'SENT' AND l.sentAt >= :startOfDay AND l.sentAt < :endOfDay ORDER BY l.sentAt ASC")
    List<ChecklistAlertSendLog> findDailySent(@Param("startOfDay") LocalDateTime startOfDay, @Param("endOfDay") LocalDateTime endOfDay);

    Page<ChecklistAlertSendLog> findAllByOrderBySentAtDesc(Pageable pageable);

    /** Retorna apenas envios efetivos (SENT/FAILED) ordenados por data decrescente. */
    @Query("SELECT l FROM ChecklistAlertSendLog l WHERE l.status <> 'SKIPPED' ORDER BY l.sentAt DESC")
    List<ChecklistAlertSendLog> findSentAndFailed();

}
