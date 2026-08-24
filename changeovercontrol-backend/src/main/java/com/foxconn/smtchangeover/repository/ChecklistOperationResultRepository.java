package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistOperationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChecklistOperationResultRepository extends
        JpaRepository<ChecklistOperationResult, Long>,
        RevisionRepository<ChecklistOperationResult, Long, Integer>,
        JpaSpecificationExecutor<ChecklistOperationResult> {

    List<ChecklistOperationResult> findByChecklistOperationId(Long id);

    @Query("SELECT r FROM ChecklistOperationResult r " +
           "LEFT JOIN FETCH r.checklistItem ci " +
           "LEFT JOIN FETCH ci.department " +
           "WHERE r.checklistOperation.id = :operationId " +
           "ORDER BY ci.position ASC")
    List<ChecklistOperationResult> findByChecklistOperationIdWithDetails(@Param("operationId") Long operationId);

    boolean existsById(Long id);
}
