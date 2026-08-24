package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.Assembly;
import com.foxconn.smtchangeover.repository.AssemblyRepository;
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
import java.util.Optional;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class AssemblyHistoryService {

    private final HistoryUtils historyUtils;
    private final AssemblyRepository assemblyRepository;
    private final EntityManager entityManager;

    /**
     * Campos relevantes para o histórico de Assembly.
     * Apenas mudanças de status ou de percentual de material recebido são exibidas.
     */
    private static final Set<String> RELEVANT_PROPERTIES =
            Set.of("status", "materialReceivedPercentage");

    /**
     * Critério Envers construído dinamicamente a partir de {@link #RELEVANT_PROPERTIES}.
     * Evita duplicar as strings dos campos — a única fonte de verdade é o Set acima.
     */
    private static final AuditCriterion HAS_RELEVANT_CHANGE =
            RELEVANT_PROPERTIES.stream()
                    .map(prop -> (AuditCriterion) AuditEntity.property(prop).hasChanged())
                    .reduce(AuditEntity::or)
                    .orElseThrow(() -> new IllegalStateException("RELEVANT_PROPERTIES não pode ser vazio"));

    /**
     * Retorna o histórico paginado de uma Assembly filtrado no banco diretamente
     * pelo critério {@code hasChanged()}, evitando carregar revisões irrelevantes.
     *
     * <p>A paginação é server-side: count + dados paginados via
     * {@code setFirstResult}/{@code setMaxResults} no Envers.
     * {@code HAS_RELEVANT_CHANGE} garante que o count do banco é igual ao número
     * real de DTOs produzidos — nenhuma revisão é descartada em memória.
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getCompleteHistoryByWorkOrderId(Long workOrderId, Pageable pageable) {
        log.debug("Buscando histórico de Assembly para WorkOrder ID: {}", workOrderId);

        Optional<Assembly> assemblyOpt = assemblyRepository.findByWorkOrderId(workOrderId);
        if (assemblyOpt.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }

        Long assemblyId = assemblyOpt.get().getId();
        AuditReader reader = AuditReaderFactory.get(entityManager);

        // ── 1. Count server-side ───────────────────────────────────────────────
        long total = ((Number) reader.createQuery()
                .forRevisionsOfEntity(Assembly.class, false, true)
                .add(AuditEntity.id().eq(assemblyId))
                .add(HAS_RELEVANT_CHANGE)
                .addProjection(AuditEntity.property("id").count())
                .getSingleResult()).longValue();

        if (total == 0) return new PageImpl<>(Collections.emptyList(), pageable, 0);

        // ── 2. Data paginada server-side ────────────────────────────────────────
        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntityWithChanges(Assembly.class, true)
                .add(AuditEntity.id().eq(assemblyId))
                .add(HAS_RELEVANT_CHANGE)
                .addOrder(AuditEntity.revisionNumber().desc())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        // ── 3. Processar ────────────────────────────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();
        rows.forEach(row -> {
            RevisionType revisionType = (RevisionType) row[2];
            if (revisionType == RevisionType.MOD) {
                Set<String> changedProps = (Set<String>) row[3];
                changedProps.retainAll(RELEVANT_PROPERTIES);
                if (changedProps.isEmpty()) return;
            }
            allHistory.addAll(historyUtils.processRevision(
                    Assembly.class, row, "workOrder", assemblyOpt.get().getWorkOrder()
            ));
        });

        return new PageImpl<>(allHistory, pageable, total);
    }
}