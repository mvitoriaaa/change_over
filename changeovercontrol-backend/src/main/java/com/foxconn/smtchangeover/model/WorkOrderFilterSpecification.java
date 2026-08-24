package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FilterTerms;
import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class WorkOrderFilterSpecification {

    public static Specification<WorkOrder> currentWorkOrderFilters(
            MultiValueMap<String, String> filtros,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort,
            boolean hasPriorityAscSort,
            boolean hasDateSort
    ) {
        FilterTerms.ensureAllTermsAreValid(filtros);

        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filtros.containsKey(FilterTerms.KEY_WORD.getFilterKey())) {
                String keyword = filtros.getFirst(FilterTerms.KEY_WORD.getFilterKey()).toLowerCase();
                String likeTerm = "%" + keyword + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get(FilterTerms.PART_NUMBER.getEntityField())), likeTerm),
                        builder.like(builder.lower(root.get(FilterTerms.WORK_ORDER_SAP_NUMBER.getEntityField())), likeTerm),
                        builder.like(builder.lower(root.get(FilterTerms.SMT_LINE.getEntityField())), likeTerm)
                ));
            }

            Stream.of(
                            createWorkOrderNumberPredicate(root, filtros),
                            createPartNumberPredicate(root, filtros),
                            createPriorityPredicate(root, filtros),
                            createSmtLinePredicate(root, filtros),
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createCurrentTabStatusPredicate(root, builder, filtros)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .forEach(predicates::add);

            createCustomSortOrders(root, builder, sort).ifPresent(query::orderBy);
            if (hasPriorityAscSort && hasDateSort) {
                createPriorityWithDateSortOrders(root, builder, sort).ifPresent(query::orderBy);
            } else if (hasPriorityAscSort) {
                createCustomPrioritySortOrders(root, builder, sort).ifPresent(query::orderBy);
            } else {
                createCustomSortOrders(root, builder, sort).ifPresent(query::orderBy);
            }


            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Optional<List<Order>> createPriorityWithDateSortOrders(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            Sort sort
    ) {
        if (sort.isUnsorted()) {
            return Optional.empty();
        }

        List<Order> orders = new ArrayList<>();
        Sort.Order dateOrder = null;

        for (Sort.Order sortOrder : sort) {
            if ("openedAt".equals(sortOrder.getProperty())) {
                dateOrder = sortOrder;
                break;
            }
        }

        Expression<Integer> priorityGroup = builder.<Integer>selectCase()
                .when(builder.equal(root.get("priority"), 0), 1)
                .otherwise(0);
        orders.add(builder.asc(priorityGroup));

        Expression<Integer> nonZeroPriority = builder.<Integer>selectCase()
                .when(builder.equal(root.get("priority"), 0), 999)
                .otherwise(root.get("priority"));
        orders.add(builder.asc(nonZeroPriority));

        if (dateOrder != null) {
            Expression<Object> dateForZeroPriority = builder.<Object>selectCase()
                    .when(builder.equal(root.get("priority"), 0), root.get("openedAt"))
                    .otherwise(builder.nullLiteral(Object.class));

            if (dateOrder.getDirection() == Sort.Direction.ASC) {
                orders.add(builder.asc(dateForZeroPriority));
            } else {
                orders.add(builder.desc(dateForZeroPriority));
            }
        }

        for (Sort.Order sortOrder : sort) {
            if (!"priority".equals(sortOrder.getProperty()) &&
                    !"openedAt".equals(sortOrder.getProperty())) {

                if (sortOrder.getDirection() == Sort.Direction.ASC) {
                    orders.add(builder.asc(root.get(sortOrder.getProperty())));
                } else {
                    orders.add(builder.desc(root.get(sortOrder.getProperty())));
                }
            }
        }

        return Optional.of(orders);
    }

    private static Optional<List<Order>> createCustomPrioritySortOrders(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            Sort sort
    ) {
        if (sort.isUnsorted()) {
            return Optional.empty();
        }

        List<Order> orders = new ArrayList<>();

        for (Sort.Order sortOrder : sort) {
            if ("priority".equals(sortOrder.getProperty()) && sortOrder.getDirection() == Sort.Direction.ASC) {
                Expression<Integer> caseWhen = builder.<Integer>selectCase()
                        .when(builder.equal(root.get("priority"), 0), 1)
                        .otherwise(0);
                orders.add(builder.asc(caseWhen));
                orders.add(builder.asc(root.get("priority")));
            } else {
                if (sortOrder.getDirection() == Sort.Direction.ASC) {
                    orders.add(builder.asc(root.get(sortOrder.getProperty())));
                } else {
                    orders.add(builder.desc(root.get(sortOrder.getProperty())));
                }
            }
        }
        return Optional.of(orders);
    }


    public static Specification<WorkOrder> historyWorkOrderFilters(
            MultiValueMap<String, String> filtros,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        FilterTerms.ensureAllTermsAreValid(filtros);

        return (root, query, builder) -> {

            List<Predicate> allPredicates = new ArrayList<>();

            if (filtros.containsKey(FilterTerms.KEY_WORD.getFilterKey())) {
                String keyword = filtros.getFirst(FilterTerms.KEY_WORD.getFilterKey()).toLowerCase();
                String likeTerm = "%" + keyword + "%";
                allPredicates.add(builder.or(
                        builder.like(builder.lower(root.get(FilterTerms.PART_NUMBER.getEntityField())), likeTerm),
                        builder.like(builder.lower(root.get(FilterTerms.WORK_ORDER_SAP_NUMBER.getEntityField())), likeTerm),
                        builder.like(builder.lower(root.get(FilterTerms.SMT_LINE.getEntityField())), likeTerm)
                ));
            }

            Stream.of(
                            createWorkOrderNumberPredicate(root, filtros),
                            createPartNumberPredicate(root, filtros),
                            createPriorityPredicate(root, filtros),
                            createSmtLinePredicate(root, filtros),
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createHistoryTabStatusPredicate(root, builder, filtros)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .forEach(allPredicates::add);

            createCustomSortOrders(root, builder, sort).ifPresent(query::orderBy);

            return builder.and(allPredicates.toArray(new Predicate[0]));

        };
    }

    public static Specification<WorkOrder> priorityGreaterThan(Integer value) {
        return (root, query, builder) -> {

            List<Predicate> predicates = Stream.of(
                            createInProgressPredicate(root, builder),
                            createPriorityGreaterThan(root, builder, value)
                    ).filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<WorkOrder> priorityEqualTo(Integer value) {
        return (root, query, builder) -> {

            List<Predicate> predicates = Stream.of(
                            createInProgressPredicate(root, builder),
                            createPriorityEqualTo(root, builder, value)
                    ).filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<WorkOrder> existWorkOrderInProgressByPartNumber(String partNumber) {
        return (root, query, builder) -> {
            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<WorkOrder> subRoot = subquery.from(WorkOrder.class);
            subquery.select(builder.literal(1));

            MultiValueMap<String, String> partNumberFilter = new LinkedMultiValueMap<>();
            partNumberFilter.add(FilterTerms.PART_NUMBER.getFilterKey(), partNumber);


            List<Predicate> subqueryPredicates = Stream.of(
                            createInProgressPredicate(subRoot, builder),
                            createPartNumberPredicate(subRoot, partNumberFilter)
                    ).filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            subquery.where(builder.and(subqueryPredicates.toArray(new Predicate[0])));

            return builder.exists(subquery);
        };
    }

    public static Specification<WorkOrder> findInProgressByPartNumber(String partNumber) {
        return (root, query, builder) -> {
            MultiValueMap<String, String> partNumberFilter = new LinkedMultiValueMap<>();
            partNumberFilter.add(FilterTerms.PART_NUMBER.getFilterKey(), partNumber);


            List<Predicate> predicates = Stream.of(
                            createInProgressPredicate(root, builder),
                            createPartNumberPredicate(root, partNumberFilter)
                    ).filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    /* --- Filtro por Work Order Number --- */
    private static Optional<Predicate> createWorkOrderNumberPredicate(Root<WorkOrder> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.WORK_ORDER_NUMBER);
        return values.isEmpty() ? Optional.empty() : Optional.of(root.get(FilterTerms.WORK_ORDER_NUMBER.getEntityField()).in(values));
    }

    /* --- Filtro por Part Number --- */
    private static Optional<Predicate> createPartNumberPredicate(Root<WorkOrder> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PART_NUMBER);
        return values.isEmpty() ? Optional.empty() : Optional.of(root.get(FilterTerms.PART_NUMBER.getEntityField()).in(values));
    }

    /* --- Filtro por Status --- */
    private static Optional<Predicate> createStatusPredicate(Root<WorkOrder> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.STATUS);
        if (values.isEmpty()) {
            return Optional.empty();
        }

        try {
            List<Status> statusEnums = values.stream()
                    .map(String::toUpperCase)
                    .map(Status::valueOf)
                    .collect(Collectors.toList());

            if (statusEnums.isEmpty()) {
                return Optional.empty();
            }

            return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(statusEnums));

        } catch (IllegalArgumentException e) {
            log.error("Valor de status inválido recebido nos filtros: {}", e.getMessage());

            return Optional.empty();
        }
    }


    /* --- Filtro por Priority --- */
    private static Optional<Predicate> createPriorityPredicate(Root<WorkOrder> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PRIORITY);
        return values.isEmpty() ? Optional.empty() : Optional.of(root.get(FilterTerms.PRIORITY.getEntityField()).in(values));
    }

    /* --- Filtro por SMT Line --- */
    private static Optional<Predicate> createSmtLinePredicate(Root<WorkOrder> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.SMT_LINE);
        return values.isEmpty() ? Optional.empty() : Optional.of(root.get(FilterTerms.SMT_LINE.getEntityField()).in(values));
    }

    /* --- Filtro por Date --- */
    private static Optional<Predicate> createDateRangePredicate(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        return GenericSpecification.buildDateRangePredicate(root, builder, FilterTerms.CREATION_WORK_ORDER, startDate, endDate);
    }

    /* --- Filtro por Work Ordes canceladas a menos de 24 hr  --- */
    private static Optional<Predicate> createRecentlyCanceledPredicate(Root<WorkOrder> root, CriteriaQuery<?> query) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<RecentlyCanceledWo> subRoot = subquery.from(RecentlyCanceledWo.class);
        subquery.select(subRoot.get("workOrder"));
        return Optional.of(root.get("id").in(subquery));
    }

    /* --- Filtro da aba Histórico: apenas COMPLETED + CANCELLED --- */
    private static Optional<Predicate> createHistoryTabStatusPredicate(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros
    ) {
        List<Status> allowedStatuses = List.of(Status.COMPLETED, Status.CANCELLED);

        if (!filtros.containsKey(FilterTerms.STATUS.getFilterKey())) {
            return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(allowedStatuses));
        }

        List<Status> requested = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.STATUS)
                .stream()
                .map(String::toUpperCase)
                .filter(s -> allowedStatuses.stream().anyMatch(a -> a.name().equals(s)))
                .map(Status::valueOf)
                .toList();

        if (requested.isEmpty()) {
            return Optional.of(builder.disjunction());
        }

        return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(requested));
    }

    /* --- Filtro da aba Atual: NO_STARTED + IN_PROGRESS --- */
    private static Optional<Predicate> createCurrentTabStatusPredicate(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros
    ) {
        List<Status> allowedStatuses = List.of(Status.NO_STARTED, Status.IN_PROGRESS);

        if (!filtros.containsKey(FilterTerms.STATUS.getFilterKey())) {
            return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(allowedStatuses));
        }

        List<Status> requested = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.STATUS)
                .stream()
                .map(String::toUpperCase)
                .filter(s -> allowedStatuses.stream().anyMatch(a -> a.name().equals(s)))
                .map(Status::valueOf)
                .toList();

        if (requested.isEmpty()) {
            return Optional.of(builder.disjunction());
        }

        return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(requested));
    }

    /* --- Filtro de status para WOs "Não Ativas" (Padrão: exclui Em Progresso) --- */
    private static Optional<Predicate> createNonInProgressOrFilteredStatusPredicate(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros
    ) {
        if (filtros.containsKey(FilterTerms.STATUS.getFilterKey())) {
            List<String> requestedStatuses = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.STATUS);

            if (requestedStatuses.isEmpty()) {
                return Optional.empty();
            }

            try {
                List<Status> statusEnums = requestedStatuses.stream()
                        .filter(status -> !Status.IN_PROGRESS.name().equalsIgnoreCase(status))
                        .map(String::toUpperCase)
                        .map(Status::valueOf)
                        .collect(Collectors.toList());
                return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(statusEnums));

            } catch (IllegalArgumentException e) {
                System.err.println("Valor de status inválido recebido nos filtros: " + e.getMessage());
                return Optional.of(builder.disjunction());
            }
        } else {
            return Optional.of(builder.notEqual(root.get(FilterTerms.STATUS.getEntityField()), Status.IN_PROGRESS));
        }
    }

    /* --- Filtro por In_Progress status --- */
    private static Optional<Predicate> createInProgressPredicate(Root<WorkOrder> root, CriteriaBuilder builder) {
        return Optional.of(builder.equal(root.get(FilterTerms.STATUS.getEntityField()), Status.IN_PROGRESS));
    }

    /* --- Filtro por Priority maior que o indicado --- */
    private static Optional<Predicate> createPriorityGreaterThan(Root<WorkOrder> root, CriteriaBuilder builder, Integer value) {
        return Optional.of(builder.greaterThanOrEqualTo(root.get(FilterTerms.PRIORITY.getEntityField()), value));
    }

    private static Optional<Predicate> createPriorityEqualTo(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            Integer value
    ) {
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(builder.equal(root.get(FilterTerms.PRIORITY.getEntityField()), value));
    }

    private static Optional<List<Order>> createCustomSortOrders(
            Root<WorkOrder> root,
            CriteriaBuilder builder,
            Sort sort
    ) {
        if (sort == null || sort.isUnsorted()) {
            Order order = builder.desc(root.get(FilterTerms.CREATION_WORK_ORDER.getEntityField()));
            return Optional.of(List.of(order));
        }

        List<Order> orders = new ArrayList<>();

        for (Sort.Order order : sort) {
            if (FilterTerms.PRIORITY.getEntityField().equalsIgnoreCase(order.getProperty())) {
                if (order.isAscending()) {
                    Expression<Integer> ascCase = builder.selectCase()
                            .when(
                                    builder.equal(root.get(FilterTerms.PRIORITY.getEntityField()), 0),
                                    builder.literal(1)
                            ).otherwise(builder.literal(0)).as(Integer.class);

                    orders.add(builder.asc(ascCase));

                    orders.add(builder.desc(root.get(FilterTerms.PRIORITY.getEntityField())));

                } else {
                    Expression<Integer> descCase = builder.selectCase()
                            .when(
                                    builder.equal(root.get(FilterTerms.PRIORITY.getEntityField()), 0),
                                    builder.literal(99)
                            )
                            .otherwise(root.get(FilterTerms.PRIORITY.getEntityField())).as(Integer.class);

                    orders.add(builder.asc(descCase));
                }
            } else {
                orders.add(order.isAscending()
                        ? builder.asc(root.get(order.getProperty()))
                        : builder.desc(root.get(order.getProperty())));
            }
        }

        return orders.isEmpty() ? Optional.empty() : Optional.of(orders);
    }
}