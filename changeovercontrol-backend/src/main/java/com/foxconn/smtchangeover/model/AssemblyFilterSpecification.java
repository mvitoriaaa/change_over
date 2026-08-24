package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.enums.FilterTerms;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
public class AssemblyFilterSpecification {

    public static Specification<Assembly> currentAssemblyFilters(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {
            List<Predicate> predicates = Stream.of(
//                            createBaseKittingPredicate(root, builder),
                            createSearchPredicate(root, builder, filters),
                            createPartNumbersPredicate(root, filters),
                            createSmtLinesPredicate(root, filters),
                            createAssemblyStatusPredicate(root, filters),
                            createPrioritiesPredicate(root, builder, filters),
                            createDateRangePredicate(root, builder, startDate, endDate)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

//    private static Optional<Predicate> createBaseKittingPredicate(
//            Root<Assembly> root,
//            CriteriaBuilder builder
//    ) {
//        Join<Assembly, WorkOrder> workOrderJoin = root.join("workOrder", JoinType.INNER);
//
//        Predicate workOrderInProgress = builder.equal(workOrderJoin.get("status"), "IN_PROGRESS");
//        Predicate materialReceived = builder.greaterThan(root.get("materialReceivedPercentage"), 0);
//
//        return Optional.of(builder.and(workOrderInProgress, materialReceived));
//    }

    private static Optional<Predicate> createSearchPredicate(
            Root<Assembly> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filters
    ) {
        List<String> searchTerms = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.KEY_WORD);
        if (searchTerms.isEmpty()) {
            return Optional.empty();
        }

        String searchTerm = "%" + searchTerms.get(0).toLowerCase() + "%";
        Join<Assembly, WorkOrder> workOrderJoin = root.join("workOrder", JoinType.INNER);

        Predicate searchPredicate = builder.or(
                builder.like(builder.lower(workOrderJoin.get(FilterTerms.WORK_ORDER_NUMBER.getEntityField())), searchTerm),
                builder.like(builder.lower(workOrderJoin.get(FilterTerms.WORK_ORDER_SAP_NUMBER.getEntityField())), searchTerm),
                builder.like(builder.lower(workOrderJoin.get(FilterTerms.PART_NUMBER.getEntityField())), searchTerm),
                builder.like(builder.lower(workOrderJoin.get(FilterTerms.SMT_LINE.getEntityField())), searchTerm)
        );

        return Optional.of(searchPredicate);
    }

    private static Optional<Predicate> createPrioritiesPredicate(
            Root<Assembly> root,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filters
    ) {
        List<String> priorities = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.PRIORITY);
        if (priorities.isEmpty()) {
            return Optional.empty();
        }

        Join<Assembly, WorkOrder> workOrderJoin = root.join("workOrder", JoinType.INNER);
        List<Predicate> priorityPredicates = new ArrayList<>();

        for (String priority : priorities) {
            if ("NO_PRIORITY".equals(priority) || "Sem prioridade".equals(priority)) {
                priorityPredicates.add(builder.isNull(workOrderJoin.get(FilterTerms.PRIORITY.getEntityField())));
            } else {
                try {
                    Integer priorityValue = Integer.valueOf(priority);
                    if (priorityValue >= 1 && priorityValue <= 9) {
                        priorityPredicates.add(builder.equal(workOrderJoin.get(FilterTerms.PRIORITY.getEntityField()), priorityValue));
                    }
                } catch (NumberFormatException e) {
                    log.warn("Invalid priority value: {}", priority);
                }
            }
        }

        if (priorityPredicates.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(builder.or(priorityPredicates.toArray(new Predicate[0])));
    }

    private static Optional<Predicate> createAssemblyStatusPredicate(
            Root<Assembly> root,
            MultiValueMap<String, String> filters
    ) {
        List<String> statusList = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.STATUS);
        if (statusList.isEmpty()) {
            return Optional.empty();
        }

        List<AssemblyStatus> statusEnums = statusList.stream()
                .map(status -> {
                    return switch (status) {
                        case "Não Iniciado", "NO_STARTED" -> AssemblyStatus.NO_STARTED;
                        case "Em Andamento", "IN_PROGRESS" -> AssemblyStatus.IN_PROGRESS;
                        case "Concluído", "COMPLETED" -> AssemblyStatus.COMPLETED;
                        default -> {
                            log.warn("Invalid assembly status: {}", status);
                            yield null;
                        }
                    };
                })
                .filter(status -> status != null)
                .toList();

        if (statusEnums.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(root.get(FilterTerms.STATUS.getEntityField()).in(statusEnums));
    }

    private static Optional<Predicate> createPartNumbersPredicate(
            Root<Assembly> root,
            MultiValueMap<String, String> filters
    ) {
        List<String> partNumbers = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.PART_NUMBER);
        if (partNumbers.isEmpty()) {
            return Optional.empty();
        }

        Join<Assembly, WorkOrder> workOrderJoin = root.join("workOrder", JoinType.INNER);
        return Optional.of(workOrderJoin.get(FilterTerms.PART_NUMBER.getEntityField()).in(partNumbers));
    }

    private static Optional<Predicate> createSmtLinesPredicate(
            Root<Assembly> root,
            MultiValueMap<String, String> filters
    ) {
        List<String> smtLines = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.SMT_LINE);
        if (smtLines.isEmpty()) {
            return Optional.empty();
        }

        Join<Assembly, WorkOrder> workOrderJoin = root.join("workOrder", JoinType.INNER);
        return Optional.of(workOrderJoin.get(FilterTerms.SMT_LINE.getEntityField()).in(smtLines));
    }

    private static Optional<Predicate> createDateRangePredicate(
            Root<Assembly> root,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        return GenericSpecification.buildDateRangePredicate(
                root, builder, FilterTerms.CREATION_ASSEMBLY, startDate, endDate);
    }
}