package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.TrItem;
import com.foxconn.smtchangeover.model.WorkOrder;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.hibernate.envers.query.criteria.AuditCriterion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrItemHistoryService {

    private final HistoryUtils historyUtils;
    private final EntityManager entityManager;

    private static final String WORK_ORDER_FIELD = "workOrder";
    private static final String STATUS_FIELD     = "status";

    /**
     * Campos que não devem ser exibidos no histórico de TrItem.
     * São alterados durante operações de delivery (separação progressiva),
     * que não representam mudanças de status relevantes para o histórico.
     */
    private static final Set<String> EXCLUDED_FIELDS =
            Set.of("percentageSeparation", "deliveryPercentage", "justification", "wf");

    /**
     * Critério Envers: retorna revisões de ADD, DEL ou onde {@code status} mudou.
     * Construído a partir de {@link #STATUS_FIELD} — mesma string, zero duplicação.
     */
    private static final AuditCriterion STATUS_CHANGED_OR_ADD_DEL = AuditEntity.or(
            AuditEntity.or(
                    AuditEntity.revisionType().eq(RevisionType.ADD),
                    AuditEntity.revisionType().eq(RevisionType.DEL)
            ),
            AuditEntity.property(STATUS_FIELD).hasChanged()
    );

    /**
     * Retorna o histórico paginado de um TrItem, filtrando no banco apenas
     * revisões onde o {@code status} mudou (ou o registro foi criado/deletado).
     *
     * <p>Isso exclui automaticamente revisões geradas somente por atualizações
     * de percentual de entrega. A paginação é server-side: count + dados paginados
     * via {@code setFirstResult}/{@code setMaxResults} no Envers.
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getTrItemHistory(WorkOrder workOrder, Pageable pageable) {
        log.debug("Buscando histórico de TrItem para WorkOrder ID: {}", workOrder.getId());

        AuditReader auditReader = AuditReaderFactory.get(entityManager);

        // ── 1. Count server-side ───────────────────────────────────────────────
        long total = ((Number) auditReader.createQuery()
                .forRevisionsOfEntity(TrItem.class, false, true)
                .add(AuditEntity.property(WORK_ORDER_FIELD).eq(workOrder))
                .add(STATUS_CHANGED_OR_ADD_DEL)
                .addProjection(AuditEntity.property("id").count())
                .getSingleResult()).longValue();

        if (total == 0) return new PageImpl<>(Collections.emptyList(), pageable, 0);

        // ── 2. Data paginada server-side ────────────────────────────────────────
        List<Object[]> rows = auditReader.createQuery()
                .forRevisionsOfEntityWithChanges(TrItem.class, true)
                .add(AuditEntity.property(WORK_ORDER_FIELD).eq(workOrder))
                .add(STATUS_CHANGED_OR_ADD_DEL)
                .addOrder(AuditEntity.revisionNumber().desc())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        // ── 3. Processar ────────────────────────────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();
        rows.forEach(row -> {
            RevisionType revisionType = (RevisionType) row[2];
            if (revisionType == RevisionType.MOD) {
                ((Set<String>) row[3]).removeAll(EXCLUDED_FIELDS);
            }
            allHistory.addAll(historyUtils.processRevision(TrItem.class, row, WORK_ORDER_FIELD, workOrder));
        });

        return new PageImpl<>(allHistory, pageable, total);
    }
}