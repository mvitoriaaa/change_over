package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FilterTerms;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class GenericSpecification {
    private GenericSpecification() {
    }

    static List<String> extractValuesFromFilter(MultiValueMap<String, String> filters, String key) {
        if (!filters.containsKey(key) || filters.get(key) == null) {
            return Collections.emptyList();
        }

        return filters.get(key)
                .stream()
                .flatMap(value -> Arrays.stream(value.split(",")))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    public static List<String> extractValuesFromFilter(
            MultiValueMap<String, String> filters,
            FilterTerms term
    ) {
        String key = term.getFilterKey();

        if (!filters.containsKey(key) || filters.get(key) == null) {
            return Collections.emptyList();
        }

        return filters.get(key).stream()
                .flatMap(value -> Arrays.stream(value.split(",")))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    static <T> Optional<Predicate> buildDateRangePredicate(
            Path<T> path,
            CriteriaBuilder builder,
            String dateFieldName,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        List<Predicate> datePredicates = new ArrayList<>();

        if (startDate != null) {
            datePredicates.add(builder.greaterThanOrEqualTo(path.get(dateFieldName), startDate));
        }
        if (endDate != null) {
            LocalDateTime exclusiveEndDate = endDate.plusSeconds(1);
            datePredicates.add(builder.lessThan(path.get(dateFieldName), exclusiveEndDate));
        }

        return datePredicates.isEmpty()
                ? Optional.empty()
                : Optional.of(builder.and(datePredicates.toArray(new Predicate[0])));
    }

    static <T> Optional<Predicate> buildDateRangePredicate(
            Path<T> path,
            CriteriaBuilder builder,
            FilterTerms dateFieldName,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        List<Predicate> datePredicates = new ArrayList<>();

        if (startDate != null) {
            datePredicates.add(builder.greaterThanOrEqualTo(path.get(dateFieldName.getEntityField()), startDate));
        }

        if (endDate != null) {
            LocalDateTime lastHourDate = LocalDate.now().atTime(LocalTime.of(23, 59, 59));
            if (endDate.toEpochSecond(ZoneOffset.UTC) > lastHourDate.toEpochSecond(ZoneOffset.UTC)) {
                throw new IllegalArgumentException("end date cannot be later than today's date");
            }
            LocalDateTime exclusiveEndDate = endDate.plusSeconds(1);
            datePredicates.add(builder.lessThan(path.get(dateFieldName.getEntityField()), exclusiveEndDate));
        }

        return datePredicates.isEmpty()
                ? Optional.empty()
                : Optional.of(builder.and(datePredicates.toArray(new Predicate[0])));
    }

    static <T> Optional<List<Order>> createCustomWorkOrderPrioritySortOrders(
            Root<T> root,
            CriteriaBuilder builder,
            Sort.Order order
    ) {
        if (!"woPriority".equals(order.getProperty())) {
            return Optional.empty();
        }

        Join<T, WorkOrder> woJoin = root.join("workOrder", JoinType.LEFT);
        List<Order> orders = new ArrayList<>();

        if (order.isAscending()) {
            Expression<Integer> ascCase = builder.selectCase()
                    .when(
                            builder.equal(woJoin.get(FilterTerms.PRIORITY.getEntityField()), 0),
                            builder.literal(1)
                    )
                    .otherwise(builder.literal(0)).as(Integer.class);

            orders.add(builder.asc(ascCase)); // 1. Agrupamento
            orders.add(builder.desc(woJoin.get(FilterTerms.PRIORITY.getEntityField()))); // 2. Valor
        } else {
            Expression<Integer> descCase = builder.selectCase()
                    .when(
                            builder.equal(woJoin.get(FilterTerms.PRIORITY.getEntityField()), 0),
                            builder.literal(99) // 0 vira 99 (vai pro final)
                    )
                    .otherwise(woJoin.get(FilterTerms.PRIORITY.getEntityField())) // 1-9 mantêm valor
                    .as(Integer.class);

            orders.add(builder.asc(descCase));
        }
        return Optional.of(orders);
    }

    static <T> List<Order> createStandardSortOrders(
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
}