package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.FlowHistoryUnifiedView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FlowHistoryUnifiedViewRepository extends JpaRepository<FlowHistoryUnifiedView, String> {

    Page<FlowHistoryUnifiedView> findAllByFlowId(Long flowId, Pageable pageable);
}