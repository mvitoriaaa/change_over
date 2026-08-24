package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.model.ChecklistOccurrence;
import com.foxconn.smtchangeover.records.ChecklistOccurrenceLiveFilterParams;
import com.foxconn.smtchangeover.records.LiveOperationRow;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ChecklistOccurrenceLiveQueryRepository {

    private static final String ACTIVE_STATUS_FILTER = " co.status IN ('IN_EXECUTION', 'LATE')";

    @PersistenceContext
    private EntityManager em;

    public List<LiveOperationRow> fetchActiveOperations(ChecklistOccurrenceLiveFilterParams p) {
        StringBuilder jpql = new StringBuilder(
                "SELECT co.id, wo.woSapNumber, co.smtLine, co.partNumber, co.status, co.startTime " +
                "FROM ChecklistOperation co " +
                "LEFT JOIN co.workOrder wo " +
                "WHERE" + ACTIVE_STATUS_FILTER
        );
        appendFilters(jpql, p);
        jpql.append(" ORDER BY co.startTime ASC");

        var query = em.createQuery(jpql.toString(), Object[].class);
        bindFilters(query, p);
        return query.getResultList().stream()
                .map(r -> new LiveOperationRow(
                        ((Number) r[0]).longValue(),
                        (String) r[1],
                        (String) r[2],
                        (String) r[3],
                        (CheckListOperationStatus) r[4],
                        (LocalDateTime) r[5]))
                .toList();
    }

    public List<ChecklistOccurrence> fetchOccurrencesForOperations(List<Long> operationIds, Boolean technique) {
        if (operationIds == null || operationIds.isEmpty()) return List.of();
        StringBuilder jpql = new StringBuilder(
                "SELECT DISTINCT oc FROM ChecklistOccurrence oc " +
                "JOIN FETCH oc.checklistOperationResult cor " +
                "JOIN FETCH cor.checklistOperation co " +
                "LEFT JOIN FETCH co.workOrder wo " +
                "JOIN FETCH cor.checklistItem ci " +
                "LEFT JOIN FETCH ci.post p " +
                "LEFT JOIN FETCH ci.department d " +
                "WHERE cor.checklistOperation.id IN :operationIds"
        );
        if (technique != null) {
            jpql.append(" AND oc.technique = :technique");
        }
        jpql.append(" ORDER BY oc.createdAt DESC");

        var query = em.createQuery(jpql.toString(), ChecklistOccurrence.class)
                .setParameter("operationIds", operationIds);
        if (technique != null) {
            query.setParameter("technique", technique);
        }
        return query.getResultList();
    }

    /** operationId -> [totalItems, pendingItems] */
    public Map<Long, long[]> fetchItemTotalsAndPending(List<Long> operationIds) {
        if (operationIds == null || operationIds.isEmpty()) return Map.of();
        String jpql =
                "SELECT cor.checklistOperation.id, COUNT(cor.id), " +
                "SUM(CASE WHEN cor.value IS NULL THEN 1L ELSE 0L END) " +
                "FROM ChecklistOperationResult cor " +
                "WHERE cor.checklistOperation.id IN :operationIds " +
                "GROUP BY cor.checklistOperation.id";
        Map<Long, long[]> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("operationIds", operationIds)
                .getResultList()
                .forEach(r -> result.put(((Number) r[0]).longValue(),
                        new long[]{((Number) r[1]).longValue(), ((Number) r[2]).longValue()}));
        return result;
    }

    /** operationId -> count of distinct checklist items (results) with at least one occurrence */
    public Map<Long, Long> fetchItemsWithOccurrenceCount(List<Long> operationIds) {
        if (operationIds == null || operationIds.isEmpty()) return Map.of();
        String jpql =
                "SELECT cor.checklistOperation.id, COUNT(DISTINCT cor.id) " +
                "FROM ChecklistOccurrence oc " +
                "JOIN oc.checklistOperationResult cor " +
                "WHERE cor.checklistOperation.id IN :operationIds " +
                "GROUP BY cor.checklistOperation.id";
        Map<Long, Long> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("operationIds", operationIds)
                .getResultList()
                .forEach(r -> result.put(((Number) r[0]).longValue(), ((Number) r[1]).longValue()));
        return result;
    }

    public List<String> fetchDistinctWoSapNumbers() {
        String jpql =
                "SELECT DISTINCT wo.woSapNumber FROM ChecklistOperation co " +
                "JOIN co.workOrder wo " +
                "WHERE" + ACTIVE_STATUS_FILTER + " AND wo.woSapNumber IS NOT NULL " +
                "ORDER BY wo.woSapNumber ASC";
        return em.createQuery(jpql, String.class).getResultList();
    }

    public List<String> fetchDistinctSmtLines() {
        String jpql =
                "SELECT DISTINCT co.smtLine FROM ChecklistOperation co " +
                "WHERE" + ACTIVE_STATUS_FILTER + " AND co.smtLine IS NOT NULL " +
                "ORDER BY co.smtLine ASC";
        return em.createQuery(jpql, String.class).getResultList();
    }

    public List<String> fetchDistinctPartNumbers() {
        String jpql =
                "SELECT DISTINCT co.partNumber FROM ChecklistOperation co " +
                "WHERE" + ACTIVE_STATUS_FILTER + " AND co.partNumber IS NOT NULL " +
                "ORDER BY co.partNumber ASC";
        return em.createQuery(jpql, String.class).getResultList();
    }

    private void appendFilters(StringBuilder jpql, ChecklistOccurrenceLiveFilterParams p) {
        if (p.woSapNumbers() != null && !p.woSapNumbers().isEmpty()) {
            jpql.append(" AND wo.woSapNumber IN :woSapNumbers");
        }
        if (p.smtLines() != null && !p.smtLines().isEmpty()) {
            jpql.append(" AND co.smtLine IN :smtLines");
        }
        if (p.partNumbers() != null && !p.partNumbers().isEmpty()) {
            jpql.append(" AND co.partNumber IN :partNumbers");
        }
    }

    private <T> void bindFilters(TypedQuery<T> q, ChecklistOccurrenceLiveFilterParams p) {
        if (p.woSapNumbers() != null && !p.woSapNumbers().isEmpty()) {
            q.setParameter("woSapNumbers", p.woSapNumbers());
        }
        if (p.smtLines() != null && !p.smtLines().isEmpty()) {
            q.setParameter("smtLines", p.smtLines());
        }
        if (p.partNumbers() != null && !p.partNumbers().isEmpty()) {
            q.setParameter("partNumbers", p.partNumbers());
        }
    }
}
