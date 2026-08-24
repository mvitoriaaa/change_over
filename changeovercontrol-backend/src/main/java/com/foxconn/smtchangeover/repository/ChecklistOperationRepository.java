package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.model.WorkOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChecklistOperationRepository extends
        JpaRepository<ChecklistOperation, Long>,
        RevisionRepository<ChecklistOperation, Long, Integer>,
        JpaSpecificationExecutor<ChecklistOperation> {

    Page<ChecklistOperation> findAllByStatusIs(String status, Pageable pageable);


    @Query("""
            SELECT co
            FROM ChecklistOperation co
                                                WHERE co.partNumber = :partNumber
                                                        AND co.smtLine = :smtLine
            ORDER BY co.createdAt DESC
            """)
    List<ChecklistOperation> findByPartNumberAndSmtLine(
            @Param("partNumber") String partNumber,
            @Param("smtLine") String smtLine);


    @Query("""
            SELECT co
            FROM ChecklistOperation co
            WHERE co.smtLine = :smtLine
              AND co.partNumber = :partNumber
              AND (
                        co.status = 'IN_EXECUTION'
                        OR co.status = 'LATE'
                        )
            ORDER BY co.createdAt DESC
            """)
    List<ChecklistOperation> findByPartNumberAndSmtLineExecution(
            @Param("smtLine") String smtLine,
            @Param("partNumber") String partNumber);

    @Query("""
            SELECT co
            FROM ChecklistOperation co
                                                WHERE co.partNumber = :partNumber
                                                        AND co.smtLine = :smtLine
              AND (
                        co.status = 'IN_EXECUTION'
                        OR co.status = 'LATE'
                        )
            ORDER BY co.createdAt DESC
            """)
    List<ChecklistOperation> findByWorkOrderPartNumberAndSmtLineExecution(
            @Param("partNumber") String partNumber,
            @Param("smtLine") String smtLine);
    


    // mesmo que a IDE não esteja reconhecendo hour, está funcionando, é apenas a IDE
    @Query("""
            SELECT co
            FROM ChecklistOperation co
            WHERE co.status = 'IN_EXECUTION'
            ORDER BY co.smtLine
        """)
    List<ChecklistOperation> findLatestOperationsByLineSmt(@Param("referenceDateTime") LocalDateTime referenceDateTime);

    @Query("""
            SELECT co
            FROM ChecklistOperation co
            WHERE co.status = 'IN_EXECUTION'
            ORDER BY co.smtLine
        """)
    List<ChecklistOperation> findAllInExecution();

    @Query("""
            SELECT co
            FROM ChecklistOperation co
            WHERE co.status = 'IN_EXECUTION'
                                                        AND co.partNumber = :partNumber
                                                ORDER BY co.smtLine
        """)
    List<ChecklistOperation> findInExecutionByChecklistPartNumber(@Param("partNumber") String partNumber);

    @Query("""
            SELECT DISTINCT co.partNumber
                        FROM ChecklistOperation co
                        WHERE co.partNumber IS NOT NULL
                        ORDER BY co.partNumber ASC
            """)
    List<String> findAllDistinctPartNumbers();

    @Query("""
            SELECT DISTINCT co.smtLine
                        FROM ChecklistOperation co
                        WHERE co.smtLine IS NOT NULL
                        ORDER BY co.smtLine ASC
            """)
    List<String> findAllDistinctSmtLines();

    ChecklistOperation getChecklistOperationByWorkOrder(WorkOrder workOrder);
}