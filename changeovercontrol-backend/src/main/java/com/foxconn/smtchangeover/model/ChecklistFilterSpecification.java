package com.foxconn.smtchangeover.model;

import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ChecklistFilterSpecification {

    public static Specification<Checklist> filterByFields(MultiValueMap<String, String> filters) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            addLatestCreatedFilter(predicates, root, query, criteriaBuilder);
            addAllFilters(filters, predicates, root, criteriaBuilder);
            addCustomOrdering(query, root, criteriaBuilder);

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Checklist> filterActiveChecklists(MultiValueMap<String, String> filters) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            addLatestCreatedFilter(predicates, root, query, criteriaBuilder);
            predicates.add(criteriaBuilder.equal(root.get("enable"), true));
            addOtherFilters(filters, predicates, root, criteriaBuilder);
            addCustomOrdering(query, root, criteriaBuilder);

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Checklist> filterInactiveChecklists(MultiValueMap<String, String> filters) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            addLatestCreatedFilter(predicates, root, query, criteriaBuilder);
            predicates.add(criteriaBuilder.equal(root.get("enable"), false));
            addOtherFilters(filters, predicates, root, criteriaBuilder);
            addCustomOrdering(query, root, criteriaBuilder);

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }


    private static void addLatestCreatedFilter(List<Predicate> predicates, Root<Checklist> root,
                                               CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
        Subquery<LocalDateTime> maxUploadedAtSubquery = query.subquery(LocalDateTime.class);
        Root<Checklist> subRoot = maxUploadedAtSubquery.from(Checklist.class);
        maxUploadedAtSubquery.select(criteriaBuilder.greatest(subRoot.<LocalDateTime>get("createdAt")));
        maxUploadedAtSubquery.where(
                criteriaBuilder.equal(subRoot.get("templateName"), root.get("templateName"))
        );
        predicates.add(criteriaBuilder.equal(root.get("createdAt"), maxUploadedAtSubquery));
    }

    private static void addAllFilters(MultiValueMap<String, String> filters, List<Predicate> predicates,
                                      Root<Checklist> root, CriteriaBuilder criteriaBuilder) {
        if (filters.containsKey("templateNames")) {
            List<String> templateNames = filters.get("templateNames");
            if (templateNames != null && !templateNames.isEmpty()) {
                List<Predicate> templateNamePredicates = templateNames.stream()
                        .map(name -> criteriaBuilder.like(
                                criteriaBuilder.upper(root.get("templateName")),
                                name.toUpperCase() + "%"))
                        .collect(java.util.stream.Collectors.toList());
                predicates.add(criteriaBuilder.or(templateNamePredicates.toArray(new Predicate[0])));
            }
        }

        if (filters.containsKey("status")) {
            List<String> statusValues = filters.get("status");
            if (statusValues != null && !statusValues.isEmpty()) {
                predicates.add(root.get("status").in(statusValues));
            }
        }

        if (filters.containsKey("enable")) {
            List<String> enableValues = filters.get("enable");
            if (enableValues != null && !enableValues.isEmpty()) {
                String enableValue = enableValues.get(0);
                Boolean enableBool = Boolean.parseBoolean(enableValue);
                predicates.add(criteriaBuilder.equal(root.get("enable"), enableBool));
            }
        }
    }

    private static void addOtherFilters(MultiValueMap<String, String> filters, List<Predicate> predicates,
                                        Root<Checklist> root, CriteriaBuilder criteriaBuilder) {
        MultiValueMap<String, String> filteredParams = new LinkedMultiValueMap<>(filters);
        filteredParams.remove("enable");
        addAllFilters(filteredParams, predicates, root, criteriaBuilder);
    }

    private static void addCustomOrdering(CriteriaQuery<?> query, Root<Checklist> root,
                                          CriteriaBuilder criteriaBuilder) {
        if (query.getResultType() != null && !query.getResultType().equals(Long.class)) {
            Expression<Integer> statusOrder = criteriaBuilder.<Integer>selectCase()
                    .when(criteriaBuilder.equal(root.get("status"), "PENDING"), criteriaBuilder.literal(0))
                    .otherwise(criteriaBuilder.literal(1));

            query.orderBy(
                    criteriaBuilder.asc(statusOrder),
                    criteriaBuilder.asc(root.get("id"))
            );
        }
    }



}
