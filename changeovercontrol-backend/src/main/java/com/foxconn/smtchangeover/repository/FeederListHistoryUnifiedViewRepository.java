package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.FeederListHistoryUnifiedView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface FeederListHistoryUnifiedViewRepository extends JpaRepository<FeederListHistoryUnifiedView, String> {

    Page<FeederListHistoryUnifiedView> findAllByPartNumber(String partNumber, Pageable pageable);

    @Query("SELECT v FROM FeederListHistoryUnifiedView v WHERE v.partNumber = :partNumber " +
           "AND (:startDate IS NULL OR v.revisionDate >= :startDate) " +
           "AND (:endDate IS NULL OR v.revisionDate <= :endDate)")
    Page<FeederListHistoryUnifiedView> findAllByPartNumberAndDateRange(
            @Param("partNumber") String partNumber,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
}