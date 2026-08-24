package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.UnprocessedWorkOrderIntegration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UnprocessedWorkOrderIntegrationRepository extends
        JpaRepository<UnprocessedWorkOrderIntegration, Long>,
        RevisionRepository<UnprocessedWorkOrderIntegration, Long, Integer>,
        JpaSpecificationExecutor<UnprocessedWorkOrderIntegration> {
}