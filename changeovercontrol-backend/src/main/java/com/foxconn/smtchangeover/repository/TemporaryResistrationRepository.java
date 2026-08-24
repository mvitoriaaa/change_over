package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.TemporaryRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;

public interface TemporaryResistrationRepository extends
        JpaRepository<TemporaryRegistration, Long>,
        RevisionRepository<TemporaryRegistration, Long, Integer>,
        JpaSpecificationExecutor<TemporaryRegistration> {
}
