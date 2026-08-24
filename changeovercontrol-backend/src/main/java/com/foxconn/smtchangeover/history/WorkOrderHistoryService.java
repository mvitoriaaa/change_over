package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.WorkOrder;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.hibernate.envers.query.AuditQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderHistoryService {

    private final HistoryUtils historyUtils;
    private final EntityManager entityManager;

    private static final String FINALIZED_AT_FIELD = "finalizedAt";
    private static final String PRIORITY_FIELD     = "priority";

    private static final String REVISION_TIMESTAMP = "timestamp";

    /**
     * Retorna o histórico paginado de uma Work Order pelo seu ID,
     * com paginação server-side via duas queries Envers: count + dados.
     *
     * <p>{@code startDate} e {@code endDate} são opcionais; quando fornecidos, filtram
     * revisões pelo campo {@code timestamp} do {@code CustomRevisionEntity} (inclusivos).
     *
     * <p>Regras de filtragem (aplicadas em memória após paginar no banco):
     * <ul>
     *   <li>{@code finalizedAt} — campo interno calculado ao finalizar; removido do display.</li>
     *   <li>{@code priority} — removido quando o valor é {@code null} (reset de prioridade
     *       não é uma mudança significativa para o histórico).</li>
     * </ul>
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getWorkOrderHistory(Long id, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        log.debug("Buscando histórico de WorkOrder ID: {}, startDate={}, endDate={}", id, startDate, endDate);

        AuditReader auditReader = AuditReaderFactory.get(entityManager);

        // ── 1. Count server-side ───────────────────────────────────────────────
        AuditQuery countQuery = auditReader.createQuery()
                .forRevisionsOfEntity(WorkOrder.class, false, true)
                .add(AuditEntity.id().eq(id));
        applyDateFilter(countQuery, startDate, endDate);

        long total = ((Number) countQuery
                .addProjection(AuditEntity.property("id").count())
                .getSingleResult()).longValue();

        if (total == 0) return new PageImpl<>(Collections.emptyList(), pageable, 0);

        // ── 2. Data paginada server-side ────────────────────────────────────────
        AuditQuery dataQuery = auditReader.createQuery()
                .forRevisionsOfEntityWithChanges(WorkOrder.class, true)
                .add(AuditEntity.id().eq(id));
        applyDateFilter(dataQuery, startDate, endDate);

        List<Object[]> rows = dataQuery
                .addOrder(AuditEntity.revisionNumber().desc())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        // ── 3. Processar ────────────────────────────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();
        rows.forEach(row -> {
            RevisionType revisionType = (RevisionType) row[2];
            if (revisionType == RevisionType.MOD) {
                Set<String> changedProperties = (Set<String>) row[3];
                // finalizedAt é setado automaticamente junto com a mudança de status — não exibir
                changedProperties.remove(FINALIZED_AT_FIELD);
                // priority=null representa reset; não é uma alteração relevante para o histórico
                if (changedProperties.contains(PRIORITY_FIELD)) {
                    WorkOrder workOrder = (WorkOrder) row[0];
                    if (workOrder.getPriority() == null) {
                        changedProperties.remove(PRIORITY_FIELD);
                    }
                }
            }
            allHistory.addAll(historyUtils.processRevision(WorkOrder.class, row, "id", id));
        });

        return new PageImpl<>(allHistory, pageable, total);
    }

    private void applyDateFilter(AuditQuery query, LocalDate startDate, LocalDate endDate) {
        if (startDate != null) {
            query.add(AuditEntity.revisionProperty(REVISION_TIMESTAMP).ge(startDate.atStartOfDay()));
        }
        if (endDate != null) {
            query.add(AuditEntity.revisionProperty(REVISION_TIMESTAMP).le(endDate.atTime(LocalTime.MAX)));
        }
    }
}