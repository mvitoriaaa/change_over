package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class FlowSpecification {

    public static Specification<Flow> withFilters(
            FlowFilterTerms filters
    ) {
        return (root, query, cb) -> {
            // Garante distinct para evitar duplicatas em joins
            query.distinct(true);

            List<Predicate> predicates = Stream.of(
                            createKeywordPredicate(root, query, cb, filters.keyword()),
                            createEnabledPredicate(root, cb, filters.enabled()),
                            createUseToPredicate(root, cb, filters.useTo()),
                            createExcludeUseToPredicate(root, cb, filters.excludeUseTo()),
                            createDepartmentPredicate(root, query, cb, filters.departments())
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Optional<Predicate> createKeywordPredicate(
            Root<Flow> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            String keyword
    ) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Optional.empty();
        }

        String likePattern = "%" + keyword.toLowerCase() + "%";

        // Realiza os Joins necessários
        Join<Flow, UserRegistration> registrationJoin = root.join("registration", JoinType.LEFT);
        Join<UserRegistration, User> userJoin = registrationJoin.join("user", JoinType.LEFT);
        Join<User, Employee> employeeJoin = userJoin.join("employee", JoinType.LEFT);
        Join<Employee, JobAssignment> jaJoin = employeeJoin.join("jobAssignments", JoinType.LEFT);
        Join<JobAssignment, Department> departmentJoin = jaJoin.join("department", JoinType.LEFT);

        return Optional.of(builder.or(
                builder.like(builder.lower(root.get("title")), likePattern),
                builder.like(builder.lower(departmentJoin.get("name")), likePattern),
                builder.like(builder.lower(departmentJoin.get("description")), likePattern)
        ));
    }

    private static Optional<Predicate> createEnabledPredicate(
            Root<Flow> root,
            CriteriaBuilder builder,
            String enabled
    ) {
        if (enabled == null) return Optional.empty();

        return Optional.of(builder.equal(root.get("enabled"), Boolean.parseBoolean(enabled)));
    }

    private static Optional<Predicate> createUseToPredicate(
            Root<Flow> root,
            CriteriaBuilder builder,
            String useTo
    ) {
        if (useTo == null) return Optional.empty();

        return Optional.of(builder.like(builder.lower(root.get("useTo").as(String.class)), "%" + useTo.toLowerCase() + "%"));
    }

    private static Optional<Predicate> createExcludeUseToPredicate(
            Root<Flow> root,
            CriteriaBuilder builder,
            String excludeUseTo
    ) {
        if (excludeUseTo == null) return Optional.empty();

        return Optional.of(builder.notEqual(builder.lower(root.get("useTo").as(String.class)), excludeUseTo.toLowerCase()));
    }

    private static Optional<Predicate> createDepartmentPredicate(
            Root<Flow> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            String value
    ) {
        if (value == null) return Optional.empty();

        LocalDate today = LocalDate.now();

        Subquery<Integer> sub = query.subquery(Integer.class);
        Root<Flow> subFlow = sub.from(Flow.class);
        Join<Flow, ?> subReg = subFlow.join("registration", JoinType.INNER);
        Join<?, ?> subUser = subReg.join("user", JoinType.INNER);
        Join<?, ?> subEmp = subUser.join("employee", JoinType.INNER);
        Join<?, ?> subJa = subEmp.join("jobAssignments", JoinType.INNER);
        Join<?, ?> subDept = subJa.join("department", JoinType.INNER);

        Predicate activePeriod = builder.and(
                builder.lessThanOrEqualTo(subJa.get("startDate"), today),
                builder.or(
                        builder.isNull(subJa.get("endDate")),
                        builder.greaterThanOrEqualTo(subJa.get("endDate"), today)
                )
        );

        Predicate deptMatch;
        try {
            deptMatch = builder.equal(subDept.get("id"), Long.parseLong(value));
        } catch (NumberFormatException e) {
            deptMatch = builder.like(builder.lower(subDept.get("name")), "%" + value.toLowerCase() + "%");
        }

        sub.select(builder.literal(1)).where(builder.and(
                builder.equal(subFlow.get("id"), root.get("id")),
                activePeriod,
                deptMatch
        ));

        return Optional.of(builder.exists(sub));
    }
}