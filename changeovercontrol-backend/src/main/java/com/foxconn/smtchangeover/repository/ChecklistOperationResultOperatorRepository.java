package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistOperationResultOperator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChecklistOperationResultOperatorRepository extends
        JpaRepository<ChecklistOperationResultOperator, Long>,
        RevisionRepository<ChecklistOperationResultOperator, Long, Integer>,
        JpaSpecificationExecutor<ChecklistOperationResultOperator> {

    boolean existsById(Long id);

    List<ChecklistOperationResultOperator> findAllByChecklistResultChecklistOperationId(Long operationId);
}
