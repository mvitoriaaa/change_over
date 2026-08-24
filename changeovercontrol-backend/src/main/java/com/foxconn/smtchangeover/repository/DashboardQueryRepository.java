package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class DashboardQueryRepository {

    @PersistenceContext
    private EntityManager em;

    public List<ChecklistOperation> findOperations(LocalDateTime since, List<String> smtLines, List<String> partNumbers) {
        StringBuilder jpql = new StringBuilder(
                "SELECT co FROM ChecklistOperation co " +
                "LEFT JOIN FETCH co.checklist " +
                "LEFT JOIN FETCH co.workOrder " +
                "WHERE co.createdAt >= :since"
        );
        if (smtLines != null && !smtLines.isEmpty()) {
            jpql.append(" AND co.smtLine IN :smtLines");
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            jpql.append(" AND co.partNumber IN :partNumbers");
        }
        jpql.append(" ORDER BY co.createdAt DESC");

        TypedQuery<ChecklistOperation> query = em.createQuery(jpql.toString(), ChecklistOperation.class);
        query.setParameter("since", since);
        if (smtLines != null && !smtLines.isEmpty()) {
            query.setParameter("smtLines", smtLines);
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            query.setParameter("partNumbers", partNumbers);
        }
        return query.getResultList();
    }

    /**
     * Conta WorkOrders sem ChecklistOperation vinculado (não iniciadas), dentro do período e filtros opcionais.
     * Exclui WOs canceladas.
     */
    public long countWorkOrdersWithoutOperation(LocalDateTime since, List<String> smtLines, List<String> partNumbers) {
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(wo) FROM WorkOrder wo " +
                "WHERE NOT EXISTS (SELECT co FROM ChecklistOperation co WHERE co.workOrder = wo) " +
                "  AND wo.createdAt >= :since " +
                "  AND wo.status <> :cancelled"
        );
        if (smtLines != null && !smtLines.isEmpty()) {
            jpql.append(" AND wo.smtLine IN :smtLines");
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            jpql.append(" AND wo.partNumber IN :partNumbers");
        }

        var query = em.createQuery(jpql.toString(), Long.class);
        query.setParameter("since", since);
        query.setParameter("cancelled", Status.CANCELLED);
        if (smtLines != null && !smtLines.isEmpty()) {
            query.setParameter("smtLines", smtLines);
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            query.setParameter("partNumbers", partNumbers);
        }
        return query.getSingleResult();
    }

    /**
     * Returns Object[] rows: [description(String), startTime(LocalDateTime), endTime(LocalDateTime)]
     * Only for FINISHED operations where the result item has both start and end times.
     */
    public List<Object[]> findBottleneckRawData(LocalDateTime since, List<String> smtLines, List<String> partNumbers) {
        StringBuilder jpql = new StringBuilder(
                "SELECT cor.checklistItem.description, cor.startTime, cor.endTime " +
                "FROM ChecklistOperationResult cor " +
                "JOIN cor.checklistOperation co " +
                "WHERE co.createdAt >= :since " +
                "  AND co.status = 'FINISHED' " +
                "  AND cor.startTime IS NOT NULL " +
                "  AND cor.endTime IS NOT NULL " +
                "  AND cor.checklistItem IS NOT NULL"
        );
        if (smtLines != null && !smtLines.isEmpty()) {
            jpql.append(" AND co.smtLine IN :smtLines");
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            jpql.append(" AND co.partNumber IN :partNumbers");
        }

        var query = em.createQuery(jpql.toString(), Object[].class);
        query.setParameter("since", since);
        if (smtLines != null && !smtLines.isEmpty()) {
            query.setParameter("smtLines", smtLines);
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            query.setParameter("partNumbers", partNumbers);
        }
        return query.getResultList();
    }

    /**
     * Returns Object[] rows: [year(Integer), month(Integer), count(Long)]
     * smtLine/partNumber filters apply; date range is always fixed from caller.
     */
    public List<Object[]> findMonthlyTrend(LocalDateTime since, List<String> smtLines, List<String> partNumbers) {
        StringBuilder jpql = new StringBuilder(
                "SELECT YEAR(co.endTime), MONTH(co.endTime), COUNT(co.id) " +
                "FROM ChecklistOperation co " +
                "WHERE co.status = 'FINISHED' " +
                "  AND co.endTime IS NOT NULL " +
                "  AND co.endTime >= :since"
        );
        if (smtLines != null && !smtLines.isEmpty()) {
            jpql.append(" AND co.smtLine IN :smtLines");
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            jpql.append(" AND co.partNumber IN :partNumbers");
        }
        jpql.append(" GROUP BY YEAR(co.endTime), MONTH(co.endTime) ORDER BY YEAR(co.endTime) ASC, MONTH(co.endTime) ASC");

        var query = em.createQuery(jpql.toString(), Object[].class);
        query.setParameter("since", since);
        if (smtLines != null && !smtLines.isEmpty()) {
            query.setParameter("smtLines", smtLines);
        }
        if (partNumbers != null && !partNumbers.isEmpty()) {
            query.setParameter("partNumbers", partNumbers);
        }
        return query.getResultList();
    }
}
