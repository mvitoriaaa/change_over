package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FilterTerms;
import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public class WfSpecification {

    public static Specification<WfUnifiedView> currentWfUnifiedViewFilters(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Sort sort
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filters.containsKey("keyword")) {
                String keyword = filters.getFirst("keyword").toLowerCase();
                String likeTerm = "%" + keyword + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("partNumber")), likeTerm),
                        builder.like(builder.lower(root.get("woSapNumber")), likeTerm),
                        builder.like(builder.lower(root.get("smtLine")), likeTerm)
                ));
            }
            Stream.of(
                            createPartNumberPredicate(root, filters),
                            createSmtLinePredicate(root, filters),
                            createPriorityPredicate(root, filters),
                            createDateRangePredicate(root, builder, startDate, endDate),
                            createStatusPredicate(root, filters)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .forEach(predicates::add);

            createCustomSortOrders(root, builder, sort).ifPresent(query::orderBy);

            query.orderBy(
                    builder.asc(
                            builder.selectCase()
                                    .when(builder.greaterThan(root.get("priority"), 0), 0)
                                    .otherwise(1)
                    ),
                    builder.asc(
                            builder.selectCase()
                                    .when(builder.equal(root.get("status"), Status.CANCELLED), 1)
                                    .otherwise(0)
                    ),
                    builder.asc(root.get("priority")),
                    builder.desc(root.get("woImport"))
            );



            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Optional<Predicate> createStatusPredicate(Root<WfUnifiedView> root, MultiValueMap<String, String> filtros) {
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

            return Optional.empty();
        }
    }

    private static Optional<Predicate> createPriorityPredicate(
            Root<WfUnifiedView> root,
            MultiValueMap<String, String> filtros) {

        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PRIORITY);
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(root.get(FilterTerms.PRIORITY.getEntityField()).in(values));
    }

    private static Optional<Predicate> createPartNumberPredicate(Root<WfUnifiedView> root, MultiValueMap<String, String> filtros) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PART_NUMBER);
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(root.get(FilterTerms.PART_NUMBER.getEntityField()).in(values));
    }

    private static Optional<Predicate> createSmtLinePredicate(Root<WfUnifiedView> root, MultiValueMap<String, String> filters) {
        List<String> values = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.SMT_LINE);
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(root.get(FilterTerms.SMT_LINE.getEntityField()).in(values));
    }

    private static Optional<Predicate> createDateRangePredicate(
            Root<WfUnifiedView> root,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        return GenericSpecification.buildDateRangePredicate(
                root,
                builder,
               FilterTerms.CREATION_WF,
                startDate,
                endDate
        );
    }

    private static Optional<List<Order>> createCustomSortOrders(
            Root<WfUnifiedView> root,
            CriteriaBuilder builder,
            Sort sort
    ) {
        if (sort == null || sort.isUnsorted()) {
            Order order = builder.desc(root.get(FilterTerms.CREATION_WF.getEntityField()));
            return Optional.of(List.of(order));
        }

        List<Order> orders = new ArrayList<>();

        String property = FilterTerms.PRIORITY.getEntityField();

        for (Sort.Order order : sort) {
            if (property.equalsIgnoreCase(order.getProperty())) {
                if (order.isAscending()) {
                    Expression<Integer> ascCase = builder.selectCase()
                            .when(
                                    builder.equal(root.get(property), 0),
                                    builder.literal(1)
                            ).otherwise(builder.literal(0)).as(Integer.class);

                    orders.add(builder.asc(ascCase));

                    orders.add(builder.desc(root.get(property)));

                } else {
                    Expression<Integer> descCase = builder.selectCase()
                            .when(
                                    builder.equal(root.get(property), 0),
                                    builder.literal(99)
                            )
                            .otherwise(root.get(property)).as(Integer.class);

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
