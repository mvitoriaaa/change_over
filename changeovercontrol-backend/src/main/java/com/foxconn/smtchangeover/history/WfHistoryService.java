package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.model.WfHistoryUnifiedView;
import com.foxconn.smtchangeover.model.Wf;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.WfHistoryUnifiedViewRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WfHistoryService {

    private final HistoryUtils historyUtils;
    private final WfHistoryUnifiedViewRepository wfHistoryUnifiedViewRepository;
    private final EntityManager entityManager;

    // ── Campos de Wf ──────────────────────────────────────────────────────────
    private static final String IS_CREATED_BY_FEEDER_LIST = "isCreatedByFeederList";
    private static final String PART_NUMBER_FIELD         = "partNumber";

    // ── Campos de WorkOrder ───────────────────────────────────────────────────
    private static final String FEEDER_LIST_FIELD  = "feederList";
    private static final String BOM_FIELD          = "bom";
    private static final String FINALIZED_AT_FIELD = "finalizedAt";
    private static final String PRIORITY_FIELD     = "priority";
    private static final String WO_SAP_NUMBER_FIELD = "woSapNumber";

    // ── Campos de FeederList ──────────────────────────────────────────────────
    private static final String STATUS_FIELD = "status";

    /**
     * Retorna o histórico unificado de WF, WorkOrder e FeederList para um partNumber,
     * com paginação server-side via {@code v_unified_wf_history}.
     *
     * <p>Estratégia:
     * <ol>
     *   <li>Pagina sobre a view ({@code totalElements} preciso do banco).</li>
     *   <li>Agrupa os resultados da página por entityType.</li>
     *   <li>Carrega em batch os estados Envers de cada tipo (sem N+1).</li>
     *   <li>Aplica filtros de negócio e processa os HistoryDTOs.</li>
     * </ol>
     *
     * <p>Filtros aplicados:
     * <ul>
     *   <li><b>Wf:</b> revisões MOD onde {@code isCreatedByFeederList} mudou são descartadas.</li>
     *   <li><b>WorkOrder:</b> revisões MOD com {@code feederList} ou {@code bom} em changedProps
     *       são descartadas (FK automática); {@code finalizedAt} e {@code priority=null} são removidos.</li>
     *   <li><b>FeederList:</b> {@code status} removido de changedProps (campo interno de geração);
     *       com {@code @NotAudited} na coleção inversa, {@code workOrders} não aparece mais.</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getWFHistory(String partNumber, String woSapNumber, Pageable pageable) {
        log.debug("Buscando histórico WF para partNumber={}, woSapNumber={}", partNumber, woSapNumber);

        // ── 1. Paginação server-side via view ──────────────────────────────
        Page<WfHistoryUnifiedView> viewPage;
        if (woSapNumber != null && !woSapNumber.isBlank()) {
            viewPage = wfHistoryUnifiedViewRepository
                    .findAllForWfHistoryWithWoSap(partNumber, woSapNumber, pageable);
        } else {
            viewPage = wfHistoryUnifiedViewRepository
                    .findAllByPartNumber(partNumber, pageable);
        }

        if (viewPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        // ── 2. Agrupar por entityType ──────────────────────────────────────
        Map<String, List<WfHistoryUnifiedView>> byType = viewPage.getContent().stream()
                .collect(Collectors.groupingBy(WfHistoryUnifiedView::getEntityType));

        // ── 3. Batch load Envers por tipo ──────────────────────────────────
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        Map<String, Object[]> wfRows = batchLoadWf(auditReader, byType.get("Wf"));
        Map<String, Object[]> woRows = batchLoad(auditReader, WorkOrder.class, byType.get("WorkOrder"));
        Map<String, Object[]> flRows = batchLoad(auditReader, FeederList.class, byType.get("FeederList"));

        // ── 4. Processar na ordem da view (preserva ordenação da paginação) ─
        List<HistoryDTO> allHistory = new ArrayList<>();

        for (WfHistoryUnifiedView view : viewPage.getContent()) {
            String key = view.getRevisionId() + "_" + view.getEntityId();

            switch (view.getEntityType()) {
                case "Wf" -> {
                    Object[] row = wfRows.get(key);
                    if (row == null) continue;
                    if (!processWfRow(row, partNumber, allHistory)) continue;
                }
                case "WorkOrder" -> {
                    Object[] row = woRows.get(key);
                    if (row == null) continue;
                    String propName = (woSapNumber != null) ? WO_SAP_NUMBER_FIELD : PART_NUMBER_FIELD;
                    String propVal  = (woSapNumber != null) ? woSapNumber          : partNumber;
                    processWorkOrderRow(row, propName, propVal, allHistory);
                }
                case "FeederList" -> {
                    Object[] row = flRows.get(key);
                    if (row == null) continue;
                    processFeederListRow(row, partNumber, allHistory);
                }
                default -> log.warn("entityType desconhecido na view: {}", view.getEntityType());
            }
        }

        return new PageImpl<>(allHistory, pageable, viewPage.getTotalElements());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Processadores por tipo de entidade
    // ─────────────────────────────────────────────────────────────────────────

    /** @return false se a revisão deve ser descartada */
    @SuppressWarnings("unchecked")
    private boolean processWfRow(Object[] row, String partNumber, List<HistoryDTO> result) {
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // Revisões onde só isCreatedByFeederList mudou são internas — descartar
            if (changedProps.contains(IS_CREATED_BY_FEEDER_LIST)) return false;
        }
        result.addAll(historyUtils.processRevision(Wf.class, row, PART_NUMBER_FIELD, partNumber));
        return true;
    }

    @SuppressWarnings("unchecked")
    private void processWorkOrderRow(Object[] row, String propName, String propVal, List<HistoryDTO> result) {
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // FK automáticas — descartar toda a revisão
            if (changedProps.contains(FEEDER_LIST_FIELD) || changedProps.contains(BOM_FIELD)) return;
            // finalizedAt é calculado junto com status — remover do display
            changedProps.remove(FINALIZED_AT_FIELD);
            // priority=null é reset automático — não é mudança significativa
            if (changedProps.contains(PRIORITY_FIELD)) {
                WorkOrder wo = (WorkOrder) row[0];
                if (wo.getPriority() == null) changedProps.remove(PRIORITY_FIELD);
            }
        }
        result.addAll(historyUtils.processRevision(WorkOrder.class, row, propName, propVal));
    }

    @SuppressWarnings("unchecked")
    private void processFeederListRow(Object[] row, String partNumber, List<HistoryDTO> result) {
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            // status é campo interno de geração (IN_PROGRESS/COMPLETED) — não exibir
            ((Set<String>) row[3]).remove(STATUS_FIELD);
        }
        result.addAll(historyUtils.processRevision(FeederList.class, row, PART_NUMBER_FIELD, partNumber));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Batch loading Envers
    // ─────────────────────────────────────────────────────────────────────────

    private Map<String, Object[]> batchLoadWf(AuditReader reader, List<WfHistoryUnifiedView> views) {
        return batchLoad(reader, Wf.class, views);
    }

    /**
     * Carrega em batch todas as revisões Envers para os revisionIds da página,
     * indexando como {@code "revisionId_entityId"} para lookup O(1).
     */
    @SuppressWarnings("unchecked")
    private <T> Map<String, Object[]> batchLoad(
            AuditReader reader,
            Class<T> entityClass,
            List<WfHistoryUnifiedView> views
    ) {
        if (views == null || views.isEmpty()) return Collections.emptyMap();

        List<Long> revisionIds = views.stream()
                .map(WfHistoryUnifiedView::getRevisionId)
                .distinct()
                .toList();

        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntityWithChanges(entityClass, true)
                .add(AuditEntity.revisionNumber().in(new ArrayList<>(revisionIds)))
                .getResultList();

        Map<String, Object[]> index = new HashMap<>();
        for (Object[] row : rows) {
            CustomRevisionEntity rev = (CustomRevisionEntity) row[1];
            Long entityId = (Long) historyUtils.getPropertyObject(row[0], "id");
            if (entityId != null) {
                index.put(rev.getId() + "_" + entityId, row);
            }
        }
        return index;
    }
}