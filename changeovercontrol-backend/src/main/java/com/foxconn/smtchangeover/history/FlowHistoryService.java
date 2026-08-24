package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.AbsenceSign;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.FlowHistoryUnifiedView;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.repository.FlowHistoryUnifiedViewRepository;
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
public class FlowHistoryService {

    private final HistoryUtils historyUtils;
    private final FlowHistoryUnifiedViewRepository flowHistoryUnifiedViewRepository;
    private final EntityManager entityManager;

    // ── Campos de Flow ────────────────────────────────────────────────────────
    private static final String CREATED_BY_FIELD = "createdBy";
    private static final String CREATED_AT_FIELD = "createdAt";

    // ── Campos de UserRegistration ────────────────────────────────────────────
    private static final String FLOW_FIELD = "flow";

    // ── Campos de AbsenceSign ─────────────────────────────────────────────────
    private static final String USER_REGISTRATION_FIELD = "userRegistration";

    /**
     * Retorna o histórico unificado de Flow, UserRegistration e AbsenceSign para um flowId,
     * com paginação server-side via {@code v_unified_flow_history}.
     *
     * <p>Estratégia:
     * <ol>
     *   <li>Pagina sobre a view ({@code totalElements} preciso do banco).</li>
     *   <li>Agrupa por entityType e carrega estados Envers em batch (sem N+1).</li>
     *   <li>Aplica filtros de negócio e produz os HistoryDTOs.</li>
     * </ol>
     *
     * <p>Filtros aplicados:
     * <ul>
     *   <li><b>Flow:</b> {@code registration} não aparece mais (campo {@code @NotAudited});
     *       {@code createdBy} e {@code createdAt} removidos (campos de auditoria imutáveis).</li>
     *   <li><b>UserRegistration:</b> {@code absenceSigns} não aparece mais ({@code @NotAudited});
     *       {@code flow} removido (FK reversa sem valor para o usuário).</li>
     *   <li><b>AbsenceSign:</b> {@code temporaryRegistrations} não aparece mais ({@code @NotAudited});
     *       {@code userRegistration} removido (FK reversa).</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getFlowHistory(Long flowId, Pageable pageable) {
        log.debug("Buscando histórico de Flow ID: {}", flowId);

        // ── 1. Paginação server-side via view ──────────────────────────────
        Page<FlowHistoryUnifiedView> viewPage =
                flowHistoryUnifiedViewRepository.findAllByFlowId(flowId, pageable);

        if (viewPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        // ── 2. Agrupar por entityType ──────────────────────────────────────
        Map<String, List<FlowHistoryUnifiedView>> byType = viewPage.getContent().stream()
                .collect(Collectors.groupingBy(FlowHistoryUnifiedView::getEntityType));

        // ── 3. Batch load Envers por tipo ──────────────────────────────────
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        Map<String, Object[]> flowRows = batchLoad(auditReader, Flow.class,             byType.get("Flow"));
        Map<String, Object[]> urRows   = batchLoad(auditReader, UserRegistration.class, byType.get("UserRegistration"));
        Map<String, Object[]> absRows  = batchLoad(auditReader, AbsenceSign.class,      byType.get("AbsenceSign"));

        // ── 4. Processar na ordem da view ──────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();

        for (FlowHistoryUnifiedView view : viewPage.getContent()) {
            String key = view.getRevisionId() + "_" + view.getEntityId();

            switch (view.getEntityType()) {
                case "Flow" -> {
                    Object[] row = flowRows.get(key);
                    if (row != null) processFlowRow(row, flowId, allHistory);
                }
                case "UserRegistration" -> {
                    Object[] row = urRows.get(key);
                    if (row != null) processUserRegistrationRow(row, allHistory);
                }
                case "AbsenceSign" -> {
                    Object[] row = absRows.get(key);
                    if (row != null) processAbsenceSignRow(row, allHistory);
                }
                default -> log.warn("entityType desconhecido na view de flow: {}", view.getEntityType());
            }
        }

        return new PageImpl<>(allHistory, pageable, viewPage.getTotalElements());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Processadores por tipo de entidade
    // ─────────────────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private void processFlowRow(Object[] row, Long flowId, List<HistoryDTO> result) {
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // registration é @NotAudited — não aparece mais; createdBy/createdAt são imutáveis
            changedProps.remove(CREATED_BY_FIELD);
            changedProps.remove(CREATED_AT_FIELD);
            if (changedProps.isEmpty()) return;
        }
        result.addAll(historyUtils.processRevision(Flow.class, row, "id", flowId));
    }

    @SuppressWarnings("unchecked")
    private void processUserRegistrationRow(Object[] row, List<HistoryDTO> result) {
        UserRegistration ur = (UserRegistration) row[0];
        if (ur == null) return;

        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // absenceSigns é @NotAudited — não aparece mais; flow é FK reversa sem valor de display
            changedProps.remove(FLOW_FIELD);
            if (changedProps.isEmpty()) return;
        }
        result.addAll(historyUtils.processRevision(UserRegistration.class, row, "id", ur.getId()));
    }

    @SuppressWarnings("unchecked")
    private void processAbsenceSignRow(Object[] row, List<HistoryDTO> result) {
        AbsenceSign ab = (AbsenceSign) row[0];
        if (ab == null) return;

        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // temporaryRegistrations é @NotAudited; userRegistration é FK reversa
            changedProps.remove(USER_REGISTRATION_FIELD);
            if (changedProps.isEmpty()) return;
        }
        result.addAll(historyUtils.processRevision(AbsenceSign.class, row, "id", ab.getId()));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Batch loading Envers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Carrega em batch todas as revisões Envers para os revisionIds da página,
     * indexando como {@code "revisionId_entityId"} para lookup O(1).
     */
    @SuppressWarnings("unchecked")
    private <T> Map<String, Object[]> batchLoad(
            AuditReader reader,
            Class<T> entityClass,
            List<FlowHistoryUnifiedView> views
    ) {
        if (views == null || views.isEmpty()) return Collections.emptyMap();

        List<Long> revisionIds = views.stream()
                .map(FlowHistoryUnifiedView::getRevisionId)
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
