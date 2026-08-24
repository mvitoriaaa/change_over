package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.model.Bom;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BomHistoryService {

    private final HistoryUtils historyUtils;
    private final EntityManager entityManager;

    private static final String PART_NUMBER_FIELD = "partNumber";

    /**
     * Retorna o histórico paginado de revisões de BOM para um dado partNumber,
     * com paginação server-side via duas queries Envers: count + dados.
     *
     * <p>As coleções inversas (workOrders, feederLists) são {@code @NotAudited},
     * portanto não geram revisões espúrias e não precisam ser filtradas aqui.
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public Page<HistoryDTO> getBomHistory(String partNumber, Pageable pageable) {
        log.debug("Buscando histórico de BOM para partNumber: {}", partNumber);

        AuditReader auditReader = AuditReaderFactory.get(entityManager);

        // ── 1. Count server-side ───────────────────────────────────────────────
        long total = ((Number) auditReader.createQuery()
                .forRevisionsOfEntity(Bom.class, false, true)
                .add(AuditEntity.property(PART_NUMBER_FIELD).eq(partNumber))
                .addProjection(AuditEntity.property("id").count())
                .getSingleResult()).longValue();

        if (total == 0) return new PageImpl<>(Collections.emptyList(), pageable, 0);

        // ── 2. Data paginada server-side ────────────────────────────────────────
        List<Object[]> rows = auditReader.createQuery()
                .forRevisionsOfEntityWithChanges(Bom.class, true)
                .add(AuditEntity.property(PART_NUMBER_FIELD).eq(partNumber))
                .addOrder(AuditEntity.revisionNumber().desc())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        // ── 3. Processar ────────────────────────────────────────────────────────
        List<HistoryDTO> allHistory = new ArrayList<>();
        rows.forEach(row ->
                allHistory.addAll(historyUtils.processRevision(Bom.class, row, PART_NUMBER_FIELD, partNumber))
        );

        return new PageImpl<>(allHistory, pageable, total);
    }
}