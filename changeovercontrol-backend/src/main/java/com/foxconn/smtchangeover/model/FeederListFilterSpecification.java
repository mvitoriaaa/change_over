package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FeederListStatus;
import com.foxconn.smtchangeover.enums.FilterTerms;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
public class FeederListFilterSpecification {
    public static <T> Specification<T> currentFeederListFilters(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {

            List<Predicate> predicates = Stream.of(
                            createMostRecentByPartNumberPredicate(root, query, builder, filters, FilterTerms.CREATION_FEEDER_LIST.getEntityField()),
                            createPriorityPredicate(root, filters),
                            createDateRangePredicate(root, query, builder, startDate, endDate),
                            createSearchPredicate(root, query, builder, filters)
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
        List<Order> finalOrders = new ArrayList<>();

        finalOrders.add(createCustomFeederListStatusSortOrders(root, builder, sort).get());

        if (sort != null) {
            for (Sort.Order order : sort) {
                if (!order.getProperty().equals(FilterTerms.STATUS.getEntityField())) {
                    finalOrders.addAll(createStandardSortOrders(root, builder, order));
                }
            }
        }

        query.orderBy(finalOrders);
    }

    private static <T> Optional<Predicate> createPriorityPredicate(
            Root<T> root,
            MultiValueMap<String, String> filtros) {

        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PRIORITY);
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(root.get("workOrders").get(FilterTerms.PRIORITY.getEntityField()).in(values));
    }

    /* --- Filtro por Part Number --- */
    private static <T> Optional<Predicate> createMostRecentByPartNumberPredicate(
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros,
            String dateFieldName
    ) {
        List<String> partNumbers = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PART_NUMBER);
        List<Predicate> predicates = new ArrayList<>();

        if (!partNumbers.isEmpty()) {
            predicates.add(root.get(FilterTerms.PART_NUMBER.getEntityField()).in(partNumbers));
        }

        Class<T> entityClass = root.getModel().getBindableJavaType();

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);
        Root<T> subRoot = subquery.from(entityClass);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(dateFieldName)));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));
        predicates.add(builder.equal(root.get(dateFieldName), subquery));

        return Optional.of(builder.and(predicates.toArray(new Predicate[0])));
    }

    /* --- Filtro por Date --- */
    private static <T> Optional<Predicate> createDateRangePredicate(
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        Optional<Predicate> dateRangePredicate = GenericSpecification.buildDateRangePredicate(
                root,
                builder,
                FilterTerms.CREATION_FEEDER_LIST,
                startDate,
                endDate
        );

        if (dateRangePredicate.isEmpty()) {
            return Optional.empty();
        }

        Class<T> entityClass = root.getModel().getBindableJavaType();

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);

        Root<T> subRoot = subquery.from(entityClass);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(FilterTerms.CREATION_FEEDER_LIST.getEntityField())));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));

        Predicate isLatestPredicate = builder.equal(root.get(FilterTerms.CREATION_FEEDER_LIST.getEntityField()), subquery);

        return Optional.of(builder.and(dateRangePredicate.get(), isLatestPredicate));
    }

    private static <T> Optional<Predicate> createSearchPredicate(
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filters
    ) {
        List<String> keyword = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.KEY_WORD);

        if (keyword.isEmpty()) {
            return Optional.empty();
        }
        String likeTerm = "%" + keyword.getFirst().toLowerCase() + "%";

        Predicate likePredicate = builder.like(builder.lower(root.get(FilterTerms.PART_NUMBER.getEntityField())), likeTerm);

        Class<T> entityClass = root.getModel().getBindableJavaType();

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);
        Root<T> subRoot = subquery.from(entityClass);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(FilterTerms.CREATION_FEEDER_LIST.getEntityField())));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));

        Predicate isLatestPredicate = builder.equal(root.get(FilterTerms.CREATION_FEEDER_LIST.getEntityField()), subquery);

        return Optional.of(builder.and(likePredicate, isLatestPredicate));
    }

    private static <T> List<Order> createStandardSortOrders(
            Root<T> root,
            CriteriaBuilder builder,
            Sort.Order order
    ) {
        return List.of(
                order.isAscending()
                        ? builder.asc(root.get(order.getProperty()))
                        : builder.desc(root.get(order.getProperty()))
        );
    }

    private static <T> Optional<Order> createCustomFeederListStatusSortOrders(
            Root<T> root,
            CriteriaBuilder builder,
            Sort sort
    ) {

        boolean hasStatusOrder = sort != null && sort.stream()
                .anyMatch(order ->
                        order.getProperty().equals(FilterTerms.STATUS.getEntityField())
                );

        Expression<Integer> statusPriorityExpression = builder.selectCase()
                .when(builder.equal(root.get(FilterTerms.STATUS.getEntityField()), FeederListStatus.IN_PROGRESS), 1)
                .when(builder.equal(root.get(FilterTerms.STATUS.getEntityField()), FeederListStatus.COMPLETED), 2)
                .otherwise(3)
                .as(Integer.class);

        if (!hasStatusOrder) {
            return Optional.of(builder.asc(statusPriorityExpression));
        }

        Sort.Order statusOrder = sort.stream().filter(o -> o.getProperty().equals(FilterTerms.STATUS.getEntityField())).findFirst().get();

        Order customOrder = statusOrder.isAscending()
                ? builder.asc(statusPriorityExpression)
                : builder.desc(statusPriorityExpression);
        return Optional.of(customOrder);
    }
}