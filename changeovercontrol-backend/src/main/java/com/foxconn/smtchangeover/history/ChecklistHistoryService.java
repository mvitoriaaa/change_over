package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistHistoryUnifiedView1;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Requirements;
import com.foxconn.smtchangeover.model.ResourceItems;
import com.foxconn.smtchangeover.model.SubItens;
import com.foxconn.smtchangeover.repository.ChecklistHistoryUnifiedViewRepository1;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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
public class ChecklistHistoryService {

    private final ChecklistHistoryUnifiedViewRepository1 checklistHistoryUnifiedViewRepository1;
    private final HistoryUtils historyUtils;
    private final EntityManager entityManager;

    // ── Campos de Checklist ───────────────────────────────────────────────────
    private static final String TOTAL_TIME_FIELD = "totalTime";

    /**
     * Retorna o histórico paginado de um Checklist e seus itens ({@link ChecklistItens}),
     * com paginação server-side via {@code v_unified_checklist_history_with_checklist_itens_history}.
     *
     * <p>Estratégia:
     * <ol>
     *   <li>Pagina sobre a view (DB conta o total preciso).</li>
     *   <li>Agrupa por entityType e carrega estados Envers em batch (sem N+1).</li>
     *   <li>Aplica filtros e produz os HistoryDTOs.</li>
     * </ol>
     *
     * <p>Filtros aplicados:
     * <ul>
     *   <li><b>Checklist:</b> {@code checklistItens} não aparece mais ({@code @NotAudited});
     *       {@code totalTime} removido (campo calculado, não editado diretamente pelo usuário).</li>
     *   <li><b>ChecklistItens:</b> nenhum filtro adicional necessário.</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getChecklistHistory(Long id, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        log.debug("Buscando histórico de Checklist ID: {}", id);

        // Normaliza o sort para evitar que parâmetros inválidos (ex: ["string"] do Swagger)
        // cheguem ao Spring Data JPA e causem PropertyReferenceException, mas preserva a
        // direção (asc/desc) solicitada para a coluna revisionDate.
        Sort.Direction direction = pageable.getSort().get()
                .findFirst()
                .map(Sort.Order::getDirection)
                .orElse(Sort.Direction.DESC);

        Pageable safePage = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(direction, "revisionDate")
        );

        Page<ChecklistHistoryUnifiedView1> viewPage = (startDate != null || endDate != null)
                ? checklistHistoryUnifiedViewRepository1.findAllByParentChecklistIdAndDateRange(id, startDate, endDate, safePage)
                : checklistHistoryUnifiedViewRepository1.findAllByParentChecklistId(id, safePage);

        if (viewPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        Map<String, List<ChecklistHistoryUnifiedView1>> byType = viewPage.getContent().stream()
                .collect(Collectors.groupingBy(ChecklistHistoryUnifiedView1::getEntityType));

        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        Map<String, Object[]> checklistRows   = batchLoad(auditReader, Checklist.class,     byType.get("Checklist"));
        Map<String, Object[]> itemRows        = batchLoad(auditReader, ChecklistItens.class, byType.get("ChecklistItem"));
        Map<String, Object[]> subItemRows     = batchLoad(auditReader, SubItens.class,       byType.get("SubItem"));
        Map<String, Object[]> resourceRows    = batchLoad(auditReader, ResourceItems.class,  byType.get("Resource"));
        Map<String, Object[]> requirementRows = batchLoad(auditReader, Requirements.class,   byType.get("Requirement"));

        // ── 4. Processar na ordem da view ──────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();

        for (ChecklistHistoryUnifiedView1 view : viewPage.getContent()) {
            String key = view.getRevisionId() + "_" + view.getEntityId();

            switch (view.getEntityType()) {
                case "Checklist" -> {
                    Object[] row = checklistRows.get(key);
                    if (row != null) processChecklistRow(row, view.getEntityId(), allHistory);
                }
                case "ChecklistItem" -> {
                    Object[] row = itemRows.get(key);
                    if (row != null) processRow(ChecklistItens.class, row, view.getEntityId(), allHistory);
                }
                case "SubItem" -> {
                    Object[] row = subItemRows.get(key);
                    if (row != null) processRow(SubItens.class, row, view.getEntityId(), allHistory);
                }
                case "Resource" -> {
                    Object[] row = resourceRows.get(key);
                    if (row != null) processRow(ResourceItems.class, row, view.getEntityId(), allHistory);
                }
                case "Requirement" -> {
                    Object[] row = requirementRows.get(key);
                    if (row != null) processRow(Requirements.class, row, view.getEntityId(), allHistory);
                }
                default -> log.warn("entityType desconhecido na view de checklist: {}", view.getEntityType());
            }
        }

        List<HistoryDTO> filteredHistory = filterByDateRange(allHistory, startDate, endDate);
        long total = filteredHistory.size() == allHistory.size() ? viewPage.getTotalElements() : filteredHistory.size();

        return new PageImpl<>(filteredHistory, pageable, total);
    }

    private List<HistoryDTO> filterByDateRange(List<HistoryDTO> history, LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null && endDate == null) return history;
        return history.stream()
                .filter(dto -> (startDate == null || !dto.getRevisionDate().isBefore(startDate))
                        && (endDate == null || !dto.getRevisionDate().isAfter(endDate)))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private void processChecklistRow(Object[] row, Long entityId, List<HistoryDTO> result) {
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            Set<String> changedProps = (Set<String>) row[3];
            // checklistItens é @NotAudited — não aparece mais
            // totalTime é calculado pelo sistema, não editado diretamente pelo usuário
            changedProps.remove(TOTAL_TIME_FIELD);
            if (changedProps.isEmpty()) return;
        }
        result.addAll(historyUtils.processRevision(Checklist.class, row, "id", entityId));
    }

    private <T> void processRow(Class<T> entityClass, Object[] row, Long entityId, List<HistoryDTO> result) {
        result.addAll(historyUtils.processRevision(entityClass, row, "id", entityId));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Batch loading Envers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Carrega em batch todas as revisões Envers de um entityClass para os revisionIds
     * presentes na página da view. Indexa como {@code "revisionId_entityId"}.
     */
    @SuppressWarnings("unchecked")
    private <T> Map<String, Object[]> batchLoad(
            AuditReader reader,
            Class<T> entityClass,
            List<ChecklistHistoryUnifiedView1> views
    ) {
        if (views == null || views.isEmpty()) return Collections.emptyMap();

        List<Long> revisionIds = views.stream()
                .map(ChecklistHistoryUnifiedView1::getRevisionId)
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
