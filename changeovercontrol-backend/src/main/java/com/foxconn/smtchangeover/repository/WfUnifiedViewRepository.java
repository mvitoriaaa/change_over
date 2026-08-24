package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.WfUnifiedView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface WfUnifiedViewRepository
        extends JpaRepository<WfUnifiedView, Long>,
        JpaSpecificationExecutor<WfUnifiedView> {


    Optional<WfUnifiedView> findByWoSapNumber(String woSapFk);
}