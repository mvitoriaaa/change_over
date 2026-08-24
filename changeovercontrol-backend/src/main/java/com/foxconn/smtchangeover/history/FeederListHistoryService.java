package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.model.FeederListHistoryUnifiedView;
import com.foxconn.smtchangeover.repository.FeederListHistoryUnifiedViewRepository;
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
public class FeederListHistoryService {

    private final HistoryUtils historyUtils;
    private final FeederListHistoryUnifiedViewRepository feederListHistoryUnifiedViewRepository;
    private final EntityManager entityManager;

    // ── Campos de FeederList ──────────────────────────────────────────────────
    private static final String PART_NUMBER_FIELD          = "partNumber";
    private static final String STATUS_FIELD               = "status";
    private static final String IS_CREATED_BY_LAST_BOM_FIELD = "isCreatedByLastBom";

    /**
     * Retorna o histórico paginado de FeederList e sua origem (BOM) para um dado partNumber,
     * com paginação server-side via {@code v_unified_feeder_list_history}.
     *
     * <p>Estratégia:
     * <ol>
     *   <li>Pagina sobre a view (DB conta o total preciso).</li>
     *   <li>Agrupa por entityType e carrega estados Envers em batch (sem N+1).</li>
     *   <li>Aplica filtros de negócio e produz os HistoryDTOs.</li>
     * </ol>
     *
     * <p>Filtros aplicados:
     * <ul>
     *   <li><b>FeederList:</b> {@code status} removido (campo interno de geração IN_PROGRESS/COMPLETED);
     *       {@code workOrders} não aparece mais ({@code @NotAudited}).</li>
     *   <li><b>Bom:</b> todas as revisões de BOM do partNumber aparecem ("BOM carregada" para a
     *       primeira, "BOM atualizada" para as demais), processadas como entidade Bom real.</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getFeederListHistory(String partNumber, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        log.debug("Buscando histórico de FeederList para partNumber: {}", partNumber);

        // ── 1. Paginação server-side via view ──────────────────────────────
        Page<FeederListHistoryUnifiedView> viewPage = (startDate != null || endDate != null)
                ? feederListHistoryUnifiedViewRepository.findAllByPartNumberAndDateRange(partNumber, startDate, endDate, pageable)
                : feederListHistoryUnifiedViewRepository.findAllByPartNumber(partNumber, pageable);

        if (viewPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        // ── 2. Agrupar por entityType ──────────────────────────────────────
        Map<String, List<FeederListHistoryUnifiedView>> byType = viewPage.getContent().stream()
                .collect(Collectors.groupingBy(FeederListHistoryUnifiedView::getEntityType));

        // ── 3. Batch load Envers por tipo ──────────────────────────────────
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        Map<String, Object[]> flRows  = batchLoad(auditReader, FeederList.class, byType.get("FeederList"));
        Map<String, Object[]> bomRows = batchLoad(auditReader, Bom.class,        byType.get("Bom"));

        // ── 4. Processar na ordem da view ──────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();

        for (FeederListHistoryUnifiedView view : viewPage.getContent()) {
            String key = view.getRevisionId() + "_" + view.getEntityId();

            switch (view.getEntityType()) {
                case "FeederList" -> {
                    Object[] row = flRows.get(key);
                    if (row != null) processFeederListRow(row, partNumber, allHistory);
                }
                case "Bom" -> {
                    Object[] row = bomRows.get(key);
                    if (row != null) processBomRow(row, partNumber, allHistory);
                }
                default -> log.warn("entityType desconhecido na view de feeder list: {}", view.getEntityType());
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

    // ─────────────────────────────────────────────────────────────────────────
    // Processadores por tipo de entidade
    // ─────────────────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private void processFeederListRow(Object[] row, String partNumber, List<HistoryDTO> result) {
        FeederList feederList = (FeederList) row[0];
        RevisionType revType = (RevisionType) row[2];
        if (revType == RevisionType.MOD) {
            // status e isCreatedByLastBom são campos internos de geração — não relevantes para o histórico de usuário
            ((Set<String>) row[3]).remove(STATUS_FIELD);
            ((Set<String>) row[3]).remove(IS_CREATED_BY_LAST_BOM_FIELD);
        }
        List<HistoryDTO> dtos = historyUtils.processRevision(FeederList.class, row, PART_NUMBER_FIELD, partNumber);
        if (feederList != null && feederList.getVersion() != null) {
            dtos.forEach(dto -> dto.setVersion(feederList.getVersion()));
        }
        result.addAll(dtos);
    }

    /**
     * Processa uma revisão de BOM diretamente como entidade Bom (não como FeederList sintética).
     * {@code historyUtils.processRevision} já compara revisões de Bom pelo mesmo partNumber
     * (entidades diferentes, já que cada upload de BOM cria um Bom novo) e decide a mensagem
     * via {@code BomHistoryMessageFormatter}: "BOM carregada X" para a primeira, "BOM atualizada
     * para a X" para as demais — mesmo mecanismo usado na tela de Produtos.
     */
    private void processBomRow(Object[] bomRow, String partNumber, List<HistoryDTO> result) {
        Bom bom = (Bom) bomRow[0];
        List<HistoryDTO> dtos = historyUtils.processRevision(Bom.class, bomRow, PART_NUMBER_FIELD, partNumber);
        if (bom != null && bom.getVersion() != null) {
            dtos.forEach(dto -> dto.setVersion(bom.getVersion()));
        }
        result.addAll(dtos);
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
            List<FeederListHistoryUnifiedView> views
    ) {
        if (views == null || views.isEmpty()) return Collections.emptyMap();

        List<Long> revisionIds = views.stream()
                .map(FeederListHistoryUnifiedView::getRevisionId)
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