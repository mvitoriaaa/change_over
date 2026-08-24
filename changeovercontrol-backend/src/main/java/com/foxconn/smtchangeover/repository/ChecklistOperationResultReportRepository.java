package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistOperationResultReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistOperationResultReportRepository extends
        JpaRepository<ChecklistOperationResultReport, Long>,
        RevisionRepository<ChecklistOperationResultReport, Long, Integer>,
        JpaSpecificationExecutor<ChecklistOperationResultReport> {

    boolean existsById(Long id);
}
