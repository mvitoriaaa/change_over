package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.TrUnifiedView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;

import java.util.List;

public interface TrUnifiedViewRepository extends
        JpaRepository<TrUnifiedView, String>,
        RevisionRepository<TrUnifiedView, String, Integer>,
        JpaSpecificationExecutor<TrUnifiedView> {

    @Query("SELECT DISTINCT tr.workOrder.partNumber FROM TrUnifiedView tr ORDER BY tr.workOrder.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    @Query("SELECT DISTINCT tr.workOrder.smtLine FROM TrUnifiedView tr ORDER BY tr.workOrder.smtLine ASC")
    List<String> findAllDistinctSmtLines();
}