package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.FeederListUnifiedView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;

public interface FeederListUnifiedViewRepository extends
        JpaRepository<FeederListUnifiedView, String>,
        RevisionRepository<FeederListUnifiedView, String, Integer>,
        JpaSpecificationExecutor<FeederListUnifiedView> {

}
