package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.TrItem;
import com.foxconn.smtchangeover.model.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;

import java.util.List;
import java.util.Optional;

public interface TrItemRepository extends
        JpaRepository<TrItem, Long>,
        RevisionRepository<TrItem, Long, Integer>,
        JpaSpecificationExecutor<TrItem> {

    @Query("SELECT DISTINCT tr.workOrder.partNumber FROM TrItem tr ORDER BY tr.workOrder.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    @Query("SELECT DISTINCT tr.workOrder.smtLine FROM TrItem tr ORDER BY tr.workOrder.smtLine ASC")
    List<String> findAllDistinctSmtLines();

    Optional<TrItem> findTrItemByWorkOrder(WorkOrder workOrder);

    Optional<TrItem> findByWorkOrder_WoSapNumber(String workOrderWoSapNumber);
}