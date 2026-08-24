package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.ChecklistAlertQueueStatus;
import com.foxconn.smtchangeover.model.ChecklistAlertQueue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChecklistAlertQueueRepository extends JpaRepository<ChecklistAlertQueue, Long> {

    boolean existsByChecklistOperationIdAndStatus(Long checklistOperationId, ChecklistAlertQueueStatus status);

    /**
     * Retorna true se existe alguma entrada PENDING para a operação.
     * Enquanto PENDING existir, o ciclo de escalada está em andamento — não criar novo nível 1.
     * Quando todas as entradas forem SENT ou SKIPPED (sem PENDING), um novo ciclo pode iniciar.
     */
    @Query("SELECT COUNT(q) > 0 FROM ChecklistAlertQueue q WHERE q.checklistOperationId = :operationId AND q.status = 'PENDING'")
    boolean hasPendingEntryForOperation(@Param("operationId") Long operationId);

    @Query("SELECT q FROM ChecklistAlertQueue q WHERE q.status = 'PENDING' AND q.scheduledSendAt <= :now ORDER BY q.scheduledSendAt ASC")
    List<ChecklistAlertQueue> findDueEntries(@Param("now") LocalDateTime now);

    List<ChecklistAlertQueue> findByChecklistOperationIdAndLevelAndStatus(
            Long checklistOperationId, Integer level, ChecklistAlertQueueStatus status);

    @Query("SELECT q FROM ChecklistAlertQueue q WHERE q.checklistOperationId = :operationId AND q.status = 'SENT'")
    List<ChecklistAlertQueue> findSentByChecklistOperationId(@Param("operationId") Long operationId);

    @Query("SELECT q FROM ChecklistAlertQueue q WHERE q.checklistOperationId = :operationId AND q.dispatchedResultIds IS NOT NULL AND q.dispatchedResultIds != ''")
    List<ChecklistAlertQueue> findWithDispatchedResultIdsByOperationId(@Param("operationId") Long operationId);

    List<ChecklistAlertQueue> findByStatus(ChecklistAlertQueueStatus status);
}
