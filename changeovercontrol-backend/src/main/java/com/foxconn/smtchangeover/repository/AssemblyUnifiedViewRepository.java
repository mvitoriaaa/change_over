package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.AssemblyUnifiedView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssemblyUnifiedViewRepository extends
        JpaRepository<AssemblyUnifiedView, String>,
        JpaSpecificationExecutor<AssemblyUnifiedView> {

    @Query("SELECT DISTINCT a.workOrder.partNumber FROM AssemblyUnifiedView a ORDER BY a.workOrder.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    @Query("SELECT DISTINCT a.workOrder.smtLine FROM AssemblyUnifiedView a ORDER BY a.workOrder.smtLine ASC")
    List<String> findAllDistinctSmtLines();

    Optional<AssemblyUnifiedView> findByWorkOrderId(Long workOrderId);
}