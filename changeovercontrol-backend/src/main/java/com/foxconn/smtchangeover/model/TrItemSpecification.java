package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FilterTerms;
import com.foxconn.smtchangeover.enums.TrItemStatus;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class TrItemSpecification {
    @FunctionalInterface
    private interface CustomSortCreator {
        <T> Optional<List<Order>> create(Root<T> root, CriteriaBuilder builder, Sort.Order order);
    }

    public static <T> Specification<T> currentTrItemViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {
            applySorting(root, query, builder, sort);

            List<Predicate> predicates = Stream.of(
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createCurrentViewTabStatusPredicate(filters, root, builder),
                            createWorkOrderPartNumberPredicate(filters, root),
                            createWorkOrderPriorityPredicate(filters, root),
                            createWorkOrderSmtLinePredicate(filters, root),
                            createSearchPredicate(root, builder, filters)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static <T> Specification<T> historyTrItemViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {
            applySorting(root, query, builder, sort);

            List<Predicate> predicates = Stream.of(
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createHistoryViewTabStatusPredicate(filters, root, builder),
                            createWorkOrderPartNumberPredicate(filters, root),
                            createWorkOrderPriorityPredicate(filters, root),
                            createWorkOrderSmtLinePredicate(filters, root),
                            createSearchPredicate(root, builder, filters)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static <T> void applySorting(
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            Sort sort
    ) {
        if (sort == null || sort.isUnsorted()) {
            sort = Sort.by(Sort.Order.desc("woPriority"));
        }

        List<CustomSortCreator> customStrategies = List.of(
                GenericSpecification::createCustomWorkOrderPrioritySortOrders
                //  <-- Adicione novos aqui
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
                FilterTerms.CREATION_TR_ITEM,
                startDate,
                endDate
        );
    }

    /* --- Combina os Predicates dos status de WorkOrder e TrItem para a aba ATUAL --- */
    private static <T> Optional<Predicate> createCurrentViewTabStatusPredicate(
            MultiValueMap<String, String> filters,
            Root<T> root,
            CriteriaBuilder builder
    ) {
        List<String> statuses = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.STATUS);

        Predicate trStatusPredicate;

        List<TrItemStatus> trItemDefaultStatus = List.of(TrItemStatus.IN_PROGRESS, TrItemStatus.NO_STARTED);

        if (statuses.isEmpty()) {
            trStatusPredicate = createTrItemStatusPredicate(trItemDefaultStatus, root).orElse(builder.disjunction());
            return Optional.of(builder.or(trStatusPredicate));
        }

        List<TrItemStatus> trStatusEnums = statuses.stream()
                .map(String::toUpperCase)
                .map(statusStr -> {
                    try {
                        return TrItemStatus.valueOf(statusStr);
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .filter(trItemDefaultStatus::contains)
                .collect(Collectors.toList());

        trStatusPredicate = createTrItemStatusPredicate(trStatusEnums, root).orElse(builder.disjunction());
        return Optional.of(builder.or(trStatusPredicate));
    }

    /* --- Combina os Predicates dos status de WorkOrder e TrItem para a aba HISTÓRICO --- */
    private static <T> Optional<Predicate> createHistoryViewTabStatusPredicate(
            MultiValueMap<String, String> filters,
            Root<T> root,
            CriteriaBuilder builder
    ) {
        List<String> statuses = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.STATUS);

        Predicate trStatusPredicate;

        List<TrItemStatus> trNoValidStatus = List.of(TrItemStatus.IN_PROGRESS, TrItemStatus.NO_STARTED);

        List<TrItemStatus> trDefaultStatus = Arrays
                .stream(TrItemStatus.values())
                .filter(status -> !trNoValidStatus.contains(status))
                .toList();

        if (statuses.isEmpty()) {
            trStatusPredicate = createTrItemStatusPredicate(trDefaultStatus, root).orElse(builder.disjunction());
            return Optional.of(builder.or(trStatusPredicate));
        }

        // Tenta converter E filtra pela lista de status de HISTÓRICO do TrItem
        List<TrItemStatus> trStatusEnums = statuses.stream()
                .map(String::toUpperCase)
                .map(statusStr -> {
                    try {
                        return TrItemStatus.valueOf(statusStr);
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .filter(trDefaultStatus::contains)
                .collect(Collectors.toList());

        trStatusPredicate = createTrItemStatusPredicate(trStatusEnums, root).orElse(builder.disjunction());

        return Optional.of(builder.or(trStatusPredicate));
    }

    /* --- Filtro por Status do TrITem --- */
    private static <T> Optional<Predicate> createTrItemStatusPredicate(
            List<TrItemStatus> statuses,
            Root<T> root
    ) {
        if (statuses.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(statuses));
    }

    /* --- Filtro por PartNumber da Work Order que existe num TrITem --- */
    private static <T> Optional<Predicate> createWorkOrderPartNumberPredicate(
            MultiValueMap<String, String> filters,
            Root<T> root
    ) {
        List<String> partNumbers = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.PART_NUMBER);

        if (partNumbers.isEmpty()) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder");
        return Optional.of(woJoin.get(FilterTerms.PART_NUMBER.getEntityField()).in(partNumbers));
    }

    /* --- Filtro por Prioridade da Work Order que existe num TrITem --- */
    private static <T> Optional<Predicate> createWorkOrderPriorityPredicate(
            MultiValueMap<String, String> filters,
            Root<T> root
    ) {
        List<String> priorities = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.PRIORITY);

        if (priorities.isEmpty()) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder");
        return Optional.of(woJoin.get(FilterTerms.PRIORITY.getEntityField()).in(priorities));
    }

    /* --- Filtro por Linha SMT da Work Order que existe num TrITem --- */
    private static <T> Optional<Predicate> createWorkOrderSmtLinePredicate(
            MultiValueMap<String, String> filters,
            Root<T> root
    ) {
        List<String> smtLines = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.SMT_LINE);

        if (smtLines.isEmpty()) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder", JoinType.LEFT);
        return Optional.of(woJoin.get(FilterTerms.SMT_LINE.getEntityField()).in(smtLines));
    }

    private static <T> Optional<Predicate> createSearchPredicate(
            Root<T> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filters
    ) {
        List<String> keyword = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.KEY_WORD);

        if (keyword.isEmpty()) {
            return Optional.empty();
        }
        String likeTerm = "%" + keyword.getFirst().toLowerCase() + "%";
        Join<T, WorkOrder> woJoin = root.join("workOrder");

        Predicate likeWorkOrderPartNumberPredicate = builder.like(
                builder.lower(woJoin.get(FilterTerms.PART_NUMBER.getEntityField())),
                likeTerm
        );

        Predicate likeWorkOrderSapNumberPredicate = builder.like(
                builder.lower(woJoin.get(FilterTerms.WORK_ORDER_SAP_NUMBER.getEntityField())),
                likeTerm
        );

        Predicate likeTrItemNumberPredicate = builder.like(
                root.get(FilterTerms.TR_ITEM_NUMBER.getEntityField()),
                likeTerm
        );

        return Optional.of(builder.or(likeWorkOrderPartNumberPredicate, likeWorkOrderSapNumberPredicate, likeTrItemNumberPredicate));
    }
}