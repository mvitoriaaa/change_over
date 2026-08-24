package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.FilterTerms;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationNextTabFilterTerms;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
public class ChecklistOperationSpecification {
    @FunctionalInterface
    private interface CustomSortCreator {
        <T> Optional<List<Order>> create(Root<T> root, CriteriaBuilder builder, Sort.Order order);
    }

    public static <T> Specification<T> nextCheckListOperationFilters(
            ChecklistOperationNextTabFilterTerms filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {

        return (root, query, builder) -> {

            List<Predicate> predicates = Stream.of(
                            creatLocationWorkOrder(filters.statuses(), root, query, builder),
                            createWorkOrderPartNumberPredicate(filters.partNumbers(), root),
                            createWorkOrderSmtLinePredicate(filters.smtLines(), root),
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createNextTabStatusPredicate(root, builder),
                            createExcludeFinishedWorkOrderPredicate(root, builder),
                            createSearchPredicate(root, builder, filters.keyword())
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            applySorting(root, query, builder, sort);

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static <T> Specification<T> historyCheckListOperationFilters(
            ChecklistOperationHistoryTabFilterTerms filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        return (root, query, builder) -> {

            List<Predicate> predicates = Stream.of(
                            createWorkOrderPartNumberPredicate(filters.partNumbers(), root),
                            createWorkOrderSmtLinePredicate(filters.smtLines(), root),
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createHistoryTabStatusPredicate(root, builder),
                            createSearchPredicate(root, builder, filters.keyword())
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            applySorting(root, query, builder, sort);

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static <T> void applySorting(
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            Sort sort
    ) {

        if (sort != null && sort.isSorted()) {
            List<CustomSortCreator> customStrategies = List.of(
                    GenericSpecification::createCustomWorkOrderPrioritySortOrders
            );

            List<Order> finalOrders = new ArrayList<>();

            for (Sort.Order order : sort) {

                Optional<List<Order>> customOrdersOpt = customStrategies.stream()
                        .map(strategy -> strategy.create(root, builder, order))
                        .filter(Optional::isPresent)
                        .map(Optional::get)
                        .findFirst();

                if (customOrdersOpt.isPresent()) {
                    finalOrders.addAll(customOrdersOpt.get());
                } else {
                    finalOrders.addAll(GenericSpecification.createStandardSortOrders(root, builder, order));
                }
            }

            if (!finalOrders.isEmpty()) {
                query.orderBy(finalOrders);
            }
            return;
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder", JoinType.LEFT);

        // CRITÉRIO 1: "Montagem Finalizada" no Topo
        // -------------------------------------------------------
        // Lógica: Se (Loc == ASSEMBLY e Status == COMPLETED) então 0, senão 1.
        // Ordenando ASC, o 0 sobe e o 1 desce.
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<WorkOrderLocation> viewRoot = subquery.from(WorkOrderLocation.class);

        subquery.select(viewRoot.get("workOrderId"));

        Predicate correlationPredicate = builder.equal(
                viewRoot.get("workOrderId"),
                woJoin.get("id")
        );

        Predicate isFinishedParams = builder.and(
                builder.equal(viewRoot.get("currentLocation"), "ASSEMBLY"),
                builder.equal(viewRoot.get("detailedStatus"), "COMPLETED")
        );

        subquery.where(builder.and(correlationPredicate, isFinishedParams));

        Expression<Integer> assemblyFinishedCase = builder.selectCase()
                .when(builder.exists(subquery), builder.literal(0)) // Prioridade Máxima
                .otherwise(builder.literal(1))
                .as(Integer.class);

        // -------------------------------------------------------
        // CRITÉRIO 2: Prioridade (0 vai para o final)
        // -------------------------------------------------------
        // Lógica: Se prioridade for 0, joga lá pro valor 99. Se não, mantêm o valor 1.
        // Isso serve apenas para separar o grupo "Com Prioridade" do "Sem Prioridade".
        Expression<Integer> priorityGroupCase = builder.selectCase()
                .when(
                        builder.equal(woJoin.get(FilterTerms.PRIORITY.getEntityField()), 0),
                        builder.literal(99)
                )
                .otherwise(builder.literal(1))
                .as(Integer.class);

        // -------------------------------------------------------
        // APLICAÇÃO DA ORDEM
        // -------------------------------------------------------
        query.orderBy(
                builder.asc(assemblyFinishedCase),               // 1. Montagem Finalizada
                builder.asc(priorityGroupCase),                  // 2. Agrupa Prioridades
                builder.asc(woJoin.get(FilterTerms.PRIORITY.getEntityField())), // 3. Valor da Prioridade
                builder.asc(woJoin.get("openedAt"))              // 4. Data
        );
    }

    /* --- Filtro por localização de qual setor a Work Order esta --- */
    private static <T> Optional<Predicate> creatLocationWorkOrder(
            List<String> requestedLocation,
            Root<T> root,
            CriteriaQuery<?> query, // Precisamos da query para criar Subquery
            CriteriaBuilder builder
    ) {

        if (requestedLocation == null || requestedLocation.isEmpty()) {
            return Optional.empty();
        }

        // 2. Configura a Subquery na View WorkOrderLocation
        // Queremos: IDs de WorkOrders cuja Location na View atenda aos critérios
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<WorkOrderLocation> viewRoot = subquery.from(WorkOrderLocation.class);
        subquery.select(viewRoot.get("workOrderId"));

        // 3. Constrói a lógica de "Engenharia Reversa" (OR entre os status pedidos)
        List<Predicate> statusConditions = new ArrayList<>();

        for (String label : requestedLocation) {
            // Converte o texto da tela ("Em Separação") para regras de banco (Location='WAREHOUSE' AND Status='IN_PROGRESS')
            createPredicateFromFriendlyStatus(label, viewRoot, builder)
                    .ifPresent(statusConditions::add);
        }

        // Aplica o OR na subquery (ex: É "Em Separação" OU "Montagem Finalizada")
        subquery.where(builder.or(statusConditions.toArray(new Predicate[0])));

        // 4. Conecta a Tabela Principal (ChecklistOperation) com a Subquery (View)
        // T.workOrder.id IN (SELECT id FROM WorkOrderLocation WHERE ...)
        Join<T, WorkOrder> woJoin = root.join("workOrder", JoinType.LEFT);

        return Optional.of(woJoin.get("id").in(subquery));
    }

    // Método auxiliar para traduzir "Texto Bonito" -> "Regra de Banco"
    private static Optional<Predicate> createPredicateFromFriendlyStatus(
            String friendlyLabel,
            Root<WorkOrderLocation> viewRoot,
            CriteriaBuilder builder
    ) {
        // Normaliza para comparar strings
        String label = friendlyLabel.trim();

        // Mapeamento reverso do seu Switch Case
        switch (label) {
            // --- ASSEMBLY ---
            case "Montagem Finalizada":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "ASSEMBLY"),
                        builder.equal(viewRoot.get("detailedStatus"), "COMPLETED")
                ));
            case "Montagem Iniciada":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "ASSEMBLY"),
                        builder.equal(viewRoot.get("detailedStatus"), "IN_PROGRESS")
                ));
            case "Separação Finalizada":
                // Seu código diz: default do switch assembly -> "Separação Finalizada"
                // Assumindo que seja NOT_STARTED ou null, ou apenas diferente dos acima
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "ASSEMBLY"),
                        builder.notEqual(viewRoot.get("detailedStatus"), "COMPLETED"),
                        builder.notEqual(viewRoot.get("detailedStatus"), "IN_PROGRESS")
                ));

            // --- WAREHOUSE ---
            case "Em Separação":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "WAREHOUSE"),
                        builder.equal(viewRoot.get("detailedStatus"), "IN_PROGRESS") // Assumindo TrItemStatus.IN_PROGRESS
                ));
            case "WF Gerada":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "WAREHOUSE"),
                        builder.notEqual(viewRoot.get("detailedStatus"), "IN_PROGRESS"),
                        builder.notEqual(viewRoot.get("detailedStatus"), "NO_STARTED")
                ));

            case "Tr Gerado":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "WAREHOUSE"),
                        builder.equal(viewRoot.get("detailedStatus"), "NO_STARTED")
                ));

            // --- OUTROS ---
            case "Feeder List Gerado":
                return Optional.of(builder.equal(viewRoot.get("currentLocation"), "KITING"));

            case "BOM Carregado":
                return Optional.of(builder.equal(viewRoot.get("currentLocation"), "FEEDER"));

            case "Aguardando Feeder":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "BOM"),
                        builder.equal(viewRoot.get("hasBom"), true)
                ));

            case "BOM não Carregada":
                return Optional.of(builder.and(
                        builder.equal(viewRoot.get("currentLocation"), "BOM"),
                        builder.equal(viewRoot.get("hasBom"), false)
                ));

            default:
                return Optional.empty();
        }
    }

    /* --- Filtro por PartNumber da Work Order que existe num TrITem --- */
    private static <T> Optional<Predicate> createWorkOrderPartNumberPredicate(
            List<String> partNumbers,
            Root<T> root
    ) {

        if (partNumbers == null || partNumbers.isEmpty()) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder");
        return Optional.of(woJoin.get(FilterTerms.PART_NUMBER.getEntityField()).in(partNumbers));
    }

    /* --- Filtro por Linha SMT da Work Order que existe num TrITem --- */
    private static <T> Optional<Predicate> createWorkOrderSmtLinePredicate(
            List<String> smtLines,
            Root<T> root
    ) {

        if (smtLines == null || smtLines.isEmpty()) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder", JoinType.LEFT);
        return Optional.of(woJoin.get(FilterTerms.SMT_LINE.getEntityField()).in(smtLines));
    }

    /* --- Filtro por Date --- */
    private static <T> Optional<Predicate> createDateRangePredicate(
            Root<T> root,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        return GenericSpecification.buildDateRangePredicate(
                root,
                builder,
                FilterTerms.CREATION_CHECKLIST_OPERATION,
                startDate,
                endDate
        );
    }

    private static <T> Optional<Predicate> createSearchPredicate(
            Root<T> root,
            CriteriaBuilder builder,
            String keyword
    ) {

        if (keyword == null || keyword.isEmpty()) {
            return Optional.empty();
        }

        String likeTerm = "%" + keyword.toLowerCase() + "%";
        Join<T, WorkOrder> woJoin = root.join("workOrder");

        Predicate likeWorkOrderSapNumberPredicate = builder.like(
                builder.lower(woJoin.get(FilterTerms.WORK_ORDER_SAP_NUMBER.getEntityField())),
                likeTerm
        );

        Predicate likeWorkOrderPartNumberPredicate = builder.like(
                builder.lower(woJoin.get(FilterTerms.PART_NUMBER.getEntityField())),
                likeTerm
        );

        Predicate likeSmtLinePredicate = builder.like(
                builder.lower(woJoin.get(FilterTerms.SMT_LINE.getEntityField())),
                likeTerm
        );

        return Optional.of(builder.or(likeWorkOrderPartNumberPredicate, likeWorkOrderSapNumberPredicate, likeSmtLinePredicate));
    }

    private static <T> Optional<Predicate> createExcludeFinishedWorkOrderPredicate(
            Root<T> root,
            CriteriaBuilder builder
    ) {
        Predicate notCompleted = builder.notEqual(root.get("workOrder").get("status"), Status.COMPLETED);
        Predicate notCancelled = builder.notEqual(root.get("workOrder").get("status"), Status.CANCELLED);
        return Optional.of(builder.and(notCompleted, notCancelled));
    }

    private static <T> Optional<Predicate> createNextTabStatusPredicate(
            Root<T> root,
            CriteriaBuilder builder
    ) {
        Predicate trStatusPredicate;

        List<CheckListOperationStatus> checkListOperationStatuses = List.of(
                CheckListOperationStatus.INCOMING,
                CheckListOperationStatus.IN_EXECUTION,
                CheckListOperationStatus.LATE
        );

        trStatusPredicate = createCheckListOperationStatusesStatusPredicate(checkListOperationStatuses, root)
                .orElse(builder.disjunction());

        return Optional.of(builder.or(trStatusPredicate));
    }

    private static <T> Optional<Predicate> createHistoryTabStatusPredicate(
            Root<T> root,
            CriteriaBuilder builder
    ) {
        Predicate trStatusPredicate;

        List<CheckListOperationStatus> checkListOperationStatuses = List.of(
                CheckListOperationStatus.FINISHED
        );

        trStatusPredicate = createCheckListOperationStatusesStatusPredicate(checkListOperationStatuses, root)
                .orElse(builder.disjunction());

        return Optional.of(builder.or(trStatusPredicate));
    }


    private static <T> Optional<Predicate> createCheckListOperationStatusesStatusPredicate(
            List<CheckListOperationStatus> statuses,
            Root<T> root
    ) {
        if (statuses.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(statuses));
    }
}