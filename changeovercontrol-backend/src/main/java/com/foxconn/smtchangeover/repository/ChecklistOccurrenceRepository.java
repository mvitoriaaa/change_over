package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistOccurrence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChecklistOccurrenceRepository extends
        JpaRepository<ChecklistOccurrence, Long>,
        RevisionRepository<ChecklistOccurrence, Long, Integer>,
        JpaSpecificationExecutor<ChecklistOccurrence> {

    Page<ChecklistOccurrence> findAllByChecklistOperationResultId(Long checklistOperationResultId, Pageable pageable);

    long countByChecklistOperationResultChecklistOperationId(Long checklistOperationId);

    @Query("SELECT o FROM ChecklistOccurrence o " +
           "WHERE o.checklistOperationResult.checklistOperation.id = :operationId")
    List<ChecklistOccurrence> findAllByChecklistOperationResultChecklistOperationId(@Param("operationId") Long operationId);

    @Query("SELECT o.checklistOperationResult.checklistOperation.id, COUNT(o.id) " +
           "FROM ChecklistOccurrence o " +
           "WHERE o.checklistOperationResult.checklistOperation.id IN :operationIds " +
           "GROUP BY o.checklistOperationResult.checklistOperation.id")
    List<Object[]> countGroupedByOperationIds(@Param("operationIds") List<Long> operationIds);
}
