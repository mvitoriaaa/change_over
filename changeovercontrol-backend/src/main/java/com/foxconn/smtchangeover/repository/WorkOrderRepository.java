package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkOrderRepository extends
        JpaRepository<WorkOrder, Long>,
        RevisionRepository<WorkOrder, Long, Integer>,
        JpaSpecificationExecutor<WorkOrder> {

    Optional<WorkOrder> findByWoNumberAndWoNumberIsNotNull(String woNumber);

    boolean existsByExternalIdWorkOrderOrWoNumber(Long externalId, String woNumber);

    Optional<WorkOrder> findByIdOrWoNumber(Long id, String woNumber);

    @Query("SELECT DISTINCT w.partNumber FROM WorkOrder w ORDER BY w.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    @Query("SELECT DISTINCT w.smtLine FROM WorkOrder w ORDER BY w.smtLine ASC")
    List<String> findAllDistinctSmtLines();

    Optional<WorkOrder> findByWoSapNumber(String woSapNumber);

    Optional<WorkOrder> findByExternalIdWorkOrderOrWoNumber(Long externalId, String woNumber);

    @Query("SELECT w FROM WorkOrder w WHERE " +
            "LOWER(w.partNumber) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "LOWER(w.woNumber) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "LOWER(w.smtLine) LIKE LOWER(CONCAT(:keyword, '%'))"
    )
    List<WorkOrder> searchWorkOrder(String keyword);

}