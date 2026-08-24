package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistHistoryUnifiedView1;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ChecklistHistoryUnifiedViewRepository1 extends
        JpaRepository<ChecklistHistoryUnifiedView1, Long> {

    Page<ChecklistHistoryUnifiedView1> findAllByParentChecklistId(Long parentChecklistId, Pageable pageable);

    @Query("SELECT v FROM ChecklistHistoryUnifiedView1 v WHERE v.parentChecklistId = :parentChecklistId " +
           "AND (:startDate IS NULL OR v.revisionDate >= :startDate) " +
           "AND (:endDate IS NULL OR v.revisionDate <= :endDate)")
    Page<ChecklistHistoryUnifiedView1> findAllByParentChecklistIdAndDateRange(
            @Param("parentChecklistId") Long parentChecklistId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
}