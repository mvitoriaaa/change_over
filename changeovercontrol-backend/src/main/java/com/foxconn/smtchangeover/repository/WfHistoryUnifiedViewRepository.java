package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.WfHistoryUnifiedView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WfHistoryUnifiedViewRepository extends JpaRepository<WfHistoryUnifiedView, String> {

    /**
     * Busca todo o histórico de WF, WorkOrder e FeederList de um partNumber,
     * sem filtro por woSapNumber (visão ampla por partNumber).
     */
    Page<WfHistoryUnifiedView> findAllByPartNumber(String partNumber, Pageable pageable);

    /**
     * Busca histórico filtrado por partNumber E woSapNumber:
     * - WF: filtra por partNumber + woSapNumber
     * - WorkOrder: filtra apenas por woSapNumber (WO tem woSapNumber único)
     * - FeederList: filtra apenas por partNumber (sem woSapNumber)
     */
    @Query("""
            SELECT v FROM WfHistoryUnifiedView v
            WHERE (v.entityType = 'Wf'        AND v.partNumber = :partNumber AND v.woSapNumber = :woSapNumber)
               OR (v.entityType = 'WorkOrder' AND v.woSapNumber = :woSapNumber)
               OR (v.entityType = 'FeederList' AND v.partNumber = :partNumber)
            ORDER BY v.revisionDate DESC
            """)
    Page<WfHistoryUnifiedView> findAllForWfHistoryWithWoSap(
            @Param("partNumber") String partNumber,
            @Param("woSapNumber") String woSapNumber,
            Pageable pageable
    );
}