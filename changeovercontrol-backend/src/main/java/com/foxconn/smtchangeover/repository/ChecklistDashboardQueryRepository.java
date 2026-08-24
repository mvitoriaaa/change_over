package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.records.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Repository
public class ChecklistDashboardQueryRepository {

    @PersistenceContext
    private EntityManager em;

    public List<DashboardOperationBasicRow> fetchOperationsBasic(
            ChecklistDashboardFilterParams p, boolean applySmtLine, boolean applyPartNumber) {
        StringBuilder jpql = new StringBuilder(
                "SELECT co.id, YEAR(co.endTime), MONTH(co.endTime), DAY(co.endTime), " +
                "co.startTime, co.endTime, co.smtLine, co.partNumber, wo.woSapNumber " +
                "FROM ChecklistOperation co " +
                "LEFT JOIN co.workOrder wo " +
                "WHERE co.status = 'FINISHED' " +
                "  AND co.endTime IS NOT NULL AND co.startTime IS NOT NULL"
        );
        appendFilters(jpql, p, true, applySmtLine, applyPartNumber);

        var query = em.createQuery(jpql.toString(), Object[].class);
        bindFilters(query, p, true, applySmtLine, applyPartNumber);
        return query.getResultList().stream()
                .map(r -> new DashboardOperationBasicRow(
                        ((Number) r[0]).longValue(),
                        ((Number) r[1]).intValue(),
                        ((Number) r[2]).intValue(),
                        ((Number) r[3]).intValue(),
                        (LocalDateTime) r[4],
                        (LocalDateTime) r[5],
                        (String) r[6],
                        (String) r[7],
                        (String) r[8]))
                .toList();
    }

    public List<DashboardOperationRow> fetchOperationsPage(ChecklistDashboardFilterParams p,
                                                           String sortBy, int offset, int size) {
        StringBuilder jpql = new StringBuilder(
                "SELECT co.id, co.partNumber, co.smtLine, co.startTime, co.endTime, " +
                "co.delayTime, co.status " +
                "FROM ChecklistOperation co " +
                "WHERE co.status = 'FINISHED' AND co.endTime IS NOT NULL"
        );
        appendFilters(jpql, p, true, true, true);
        jpql.append(resolveOperationsOrder(sortBy));

        var query = em.createQuery(jpql.toString(), Object[].class);
        bindFilters(query, p, true, true, true);
        query.setFirstResult(offset);
        query.setMaxResults(size);
        return query.getResultList().stream()
                .map(r -> new DashboardOperationRow(
                        ((Number) r[0]).longValue(),
                        (String) r[1],
                        (String) r[2],
                        (LocalDateTime) r[3],
                        (LocalDateTime) r[4],
                        r[5] != null ? ((Number) r[5]).longValue() : 0L,
                        r[6] != null ? r[6].toString() : "FINISHED"))
                .toList();
    }

    public long countOperations(ChecklistDashboardFilterParams p) {
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(co.id) FROM ChecklistOperation co " +
                "WHERE co.status = 'FINISHED' AND co.endTime IS NOT NULL"
        );
        appendFilters(jpql, p, true, true, true);

        var query = em.createQuery(jpql.toString(), Long.class);
        bindFilters(query, p, true, true, true);
        return query.getSingleResult();
    }

    public Map<Long, String> fetchFirstOperatorNames(List<Long> operationIds) {
        if (operationIds == null || operationIds.isEmpty()) return Map.of();
        String jpql =
                "SELECT cor.checklistOperation.id, op.operatorName " +
                "FROM ChecklistOperationResultOperator op " +
                "JOIN op.checklistResult cor " +
                "WHERE cor.checklistOperation.id IN :ids " +
                "  AND op.action = 'PLAY' " +
                "ORDER BY cor.checklistOperation.id ASC, op.time ASC";
        Map<Long, String> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("ids", operationIds)
                .getResultList()
                .forEach(r -> result.putIfAbsent(((Number) r[0]).longValue(), (String) r[1]));
        return result;
    }

    public Map<Long, String> fetchFirstOperatorIds(List<Long> operationIds) {
        if (operationIds == null || operationIds.isEmpty()) return Map.of();
        String jpql =
                "SELECT cor.checklistOperation.id, op.operatorId " +
                "FROM ChecklistOperationResultOperator op " +
                "JOIN op.checklistResult cor " +
                "WHERE cor.checklistOperation.id IN :ids " +
                "  AND op.action = 'PLAY' " +
                "ORDER BY cor.checklistOperation.id ASC, op.time ASC";
        Map<Long, String> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("ids", operationIds)
                .getResultList()
                .forEach(r -> result.putIfAbsent(((Number) r[0]).longValue(), (String) r[1]));
        return result;
    }

    public Map<Long, String> fetchPrimaryDepartmentNames(List<Long> operationIds) {
        if (operationIds == null || operationIds.isEmpty()) return Map.of();
        String jpql =
                "SELECT cor.checklistOperation.id, COALESCE(ci.department.description, ci.department.name) " +
                "FROM ChecklistOperationResult cor " +
                "JOIN cor.checklistItem ci " +
                "WHERE cor.checklistOperation.id IN :ids " +
                "  AND ci.department IS NOT NULL " +
                "ORDER BY cor.checklistOperation.id ASC, ci.position ASC";
        Map<Long, String> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("ids", operationIds)
                .getResultList()
                .forEach(r -> result.putIfAbsent(((Number) r[0]).longValue(), (String) r[1]));
        return result;
    }

    public Map<String, String> fetchDeptNamesByRegistration(List<String> registrationNumbers, LocalDate today) {
        if (registrationNumbers == null || registrationNumbers.isEmpty()) return Map.of();
        String jpql =
                "SELECT ja.employee.registrationNumber, COALESCE(ja.department.description, ja.department.name) " +
                "FROM JobAssignment ja " +
                "WHERE ja.employee.registrationNumber IN :regNums " +
                "  AND ja.startDate <= :today " +
                "  AND (ja.endDate IS NULL OR ja.endDate >= :today)";
        Map<String, String> result = new LinkedHashMap<>();
        em.createQuery(jpql, Object[].class)
                .setParameter("regNums", registrationNumbers)
                .setParameter("today", today)
                .getResultList()
                .forEach(r -> result.putIfAbsent((String) r[0], (String) r[1]));
        return result;
    }

    // ── unified filter helpers ────────────────────────────────────────────────

    private void appendFilters(StringBuilder jpql, ChecklistDashboardFilterParams p,
                                boolean includeDate, boolean includeSmtLine, boolean includePartNumber) {
        if (includeDate) {
            if (p.startDate() != null) jpql.append(" AND co.endTime >= :startDate");
            if (p.endDate() != null)   jpql.append(" AND co.endTime <= :endDate");
        }
        if (includeSmtLine && p.smtLines() != null && !p.smtLines().isEmpty()) {
            jpql.append(" AND co.smtLine IN :smtLines");
        }
        if (includePartNumber && p.partNumbers() != null && !p.partNumbers().isEmpty()) {
            jpql.append(" AND co.partNumber IN :partNumbers");
        }
        if (p.departmentIds() != null && !p.departmentIds().isEmpty()) {
            jpql.append(" AND EXISTS (" +
                    "SELECT 1 FROM ChecklistOperationResult cor2 " +
                    "JOIN cor2.checklistItem ci2 " +
                    "WHERE cor2.checklistOperation = co " +
                    "  AND ci2.department.id IN :departmentIds)");
        }
    }

    private <T> void bindFilters(TypedQuery<T> q, ChecklistDashboardFilterParams p,
                                  boolean includeDate, boolean includeSmtLine, boolean includePartNumber) {
        if (includeDate) {
            if (p.startDate() != null) q.setParameter("startDate", p.startDate());
            if (p.endDate() != null)   q.setParameter("endDate", p.endDate());
        }
        if (includeSmtLine && p.smtLines() != null && !p.smtLines().isEmpty()) {
            q.setParameter("smtLines", p.smtLines());
        }
        if (includePartNumber && p.partNumbers() != null && !p.partNumbers().isEmpty()) {
            q.setParameter("partNumbers", p.partNumbers());
        }
        if (p.departmentIds() != null && !p.departmentIds().isEmpty()) {
            q.setParameter("departmentIds", p.departmentIds());
        }
    }

    private String resolveOperationsOrder(String sortBy) {
        return switch (sortBy == null ? "" : sortBy) {
            case "MOST_DELAYED" -> " ORDER BY co.delayTime DESC NULLS LAST";
            case "FASTEST"      -> " ORDER BY co.delayTime ASC NULLS FIRST";
            default             -> " ORDER BY co.endTime DESC";
        };
    }
}
