
package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.enums.Status;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
public class AssemblyUnifiedViewSpecification {

    // ABA ATUAL
    public static Specification<AssemblyUnifiedView> buildActiveSpecification(
            MultiValueMap<String, String> filters) {

        return (root, query, builder) -> {
            // Join ou Fetch para evitar N+1 e permitir busca nos campos da WorkOrder
            var predicates = builder.and(
                    // Acessa o status dentro do objeto WorkOrder mapeado na View
                    builder.equal(root.get("workOrder").get("status"), Status.IN_PROGRESS),
                    root.get("assemblyStatus").in(
                            AssemblyStatus.NO_STARTED,
                            AssemblyStatus.IN_PROGRESS,
                            AssemblyStatus.PAUSED
                    )
            );

            Specification<AssemblyUnifiedView> dynamicSpecs = Specification.allOf(
                    createSearchPredicate(filters),
                    createPrioritiesPredicate(filters),
                    createPartNumbersPredicate(filters),
                    createAssemblyStatusPredicate(filters),
                    createSmtLinesPredicate(filters)
            );

            var dynamicPredicate = dynamicSpecs.toPredicate(root, query, builder);
            return dynamicPredicate != null
                    ? builder.and(predicates, dynamicPredicate)
                    : predicates;
        };
    }

    // ABA HISTÓRICO
    public static Specification<AssemblyUnifiedView> buildHistorySpecification(
            MultiValueMap<String, String> filters,
            LocalDateTime start,
            LocalDateTime end) {

        return (root, query, builder) -> {
            var predicates = builder.and(
                    builder.equal(root.get("workOrder").get("status"), Status.IN_PROGRESS),
                    builder.equal(root.get("assemblyStatus"), AssemblyStatus.COMPLETED)
            );

            Specification<AssemblyUnifiedView> dynamicSpecs = Specification.allOf(
                    createSearchPredicate(filters),
                    createPartNumbersPredicate(filters),
                    createSmtLinesPredicate(filters),
                    createAssemblyStatusPredicate(filters),
                    createDateRangePredicate(start, end)
            );

            return dynamicSpecs.toPredicate(root, query, builder) != null
                    ? builder.and(predicates, dynamicSpecs.toPredicate(root, query, builder))
                    : predicates;
        };
    }

    private static Specification<AssemblyUnifiedView> createSearchPredicate(MultiValueMap<String, String> filters) {
        return (root, query, builder) -> {
            String keyword = filters.getFirst("keyword");
            if (keyword == null || keyword.trim().isEmpty()) return null;

            String searchTerm = "%" + keyword.toLowerCase() + "%";

            // Agora buscamos nos campos da entidade WorkOrder associada
            return builder.or(
                    builder.like(builder.lower(root.get("workOrder").get("partNumber")), searchTerm),
                    builder.like(builder.lower(root.get("workOrder").get("woNumber")), searchTerm),
                    builder.like(builder.lower(root.get("workOrder").get("smtLine")), searchTerm)
            );
        };
    }

    private static Specification<AssemblyUnifiedView> createPrioritiesPredicate(MultiValueMap<String, String> filters) {
        return (root, query, builder) -> {
            List<String> priorities = filters.get("priorities");
            if (priorities == null || priorities.isEmpty()) return null;

            return root.get("workOrder").get("priority").in(
                    priorities.stream().map(Integer::valueOf).collect(Collectors.toList())
            );
        };
    }

    private static Specification<AssemblyUnifiedView> createPartNumbersPredicate(MultiValueMap<String, String> filters) {
        return (root, query, builder) -> {
            List<String> partNumbers = filters.get("partNumbers");
            if (partNumbers == null || partNumbers.isEmpty()) return null;

            return root.get("workOrder").get("partNumber").in(partNumbers);
        };
    }

    private static Specification<AssemblyUnifiedView> createSmtLinesPredicate(MultiValueMap<String, String> filters) {
        return (root, query, builder) -> {
            List<String> smtLines = filters.get("smtLines");
            if (smtLines == null || smtLines.isEmpty()) return null;

            return root.get("workOrder").get("smtLine").in(smtLines);
        };
    }

    // assemblyStatus e uploadedAt permanecem direto no root pois estão na View
    private static Specification<AssemblyUnifiedView> createAssemblyStatusPredicate(MultiValueMap<String, String> filters) {
        return (root, query, builder) -> {
            List<String> statuses = filters.get("assemblyStatuses");
            if (statuses == null || statuses.isEmpty()) return null;

            return root.get("assemblyStatus").in(
                    statuses.stream().map(AssemblyStatus::valueOf).collect(Collectors.toList())
            );
        };
    }

    private static Specification<AssemblyUnifiedView> createDateRangePredicate(LocalDateTime start, LocalDateTime end) {
        return (root, query, builder) -> {
            if (start == null && end == null) return null;
            if (start != null && end != null) return builder.between(root.get("uploadedAt"), start, end);
            return start != null
                    ? builder.greaterThanOrEqualTo(root.get("uploadedAt"), start)
                    : builder.lessThanOrEqualTo(root.get("uploadedAt"), end);
        };
    }
}