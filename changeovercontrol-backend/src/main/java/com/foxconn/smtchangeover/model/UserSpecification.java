package com.foxconn.smtchangeover.model;

import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class UserSpecification {
    public static Specification<User> withFilters(String keyword, MultiValueMap<String, String> filters) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // LEFT JOIN employees — 1-to-1, no duplicates, safe for ORDER BY
            Join<User, Employee> empJoin = root.join("employee", JoinType.LEFT);

            if (keyword != null && !keyword.trim().isEmpty()) {
                String likePattern = "%" + keyword.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("registrationNumber")), likePattern),
                        cb.like(cb.lower(empJoin.get("fullName")), likePattern)
//                        cb.like(cb.lower(empJoin.get("corporateEmail")), likePattern)
                ));
            }

            if (filters != null && !filters.isEmpty()) {
                for (Map.Entry<String, List<String>> entry : filters.entrySet()) {
                    String fieldName = entry.getKey();
                    List<String> values = entry.getValue();

                    if (fieldName.equals("passwordHash")) continue;
                    if (values == null || values.isEmpty()) continue;

                    List<Predicate> fieldPredicates = new ArrayList<>();
                    for (String value : values) {
                        if (value == null || value.trim().isEmpty()) continue;
                        Predicate p = createFieldPredicate(root, empJoin, query, cb, fieldName, value.trim());
                        if (p != null) fieldPredicates.add(p);
                    }

                    if (!fieldPredicates.isEmpty()) {
                        predicates.add(cb.or(fieldPredicates.toArray(new Predicate[0])));
                    }
                }
            }

            return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Predicate createFieldPredicate(
            Root<User> root,
            Join<User, Employee> empJoin,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            String fieldName,
            String value
    ) {
        try {
            return switch (fieldName.toLowerCase()) {
                case "registrationnumber" ->
                        cb.like(cb.lower(root.get("registrationNumber")), "%" + value.toLowerCase() + "%");

                case "fullname" -> cb.like(cb.lower(empJoin.get("fullName")), "%" + value.toLowerCase() + "%");

//                case "corporateemail" ->
//                        cb.like(cb.lower(empJoin.get("corporateEmail")), "%" + value.toLowerCase() + "%");

                case "status" -> cb.equal(root.get("status"), value);

                // EXISTS subquery needs CORRELATION with the outer query
                case "roleid" -> {
                    try {
                        Subquery<Integer> sub = query.subquery(Integer.class);
                        Root<User> subUser = sub.from(User.class);
                        // User.roles is List<UserRole>; must traverse .role to reach Role.roleId
                        Join<User, UserRole> subUserRoleJoin = subUser.join("roles", JoinType.INNER);
                        Join<UserRole, Role> subRoleJoin = subUserRoleJoin.join("role", JoinType.INNER);

                        sub.select(cb.literal(1))
                                .where(cb.and(
                                        cb.equal(subUser.get("registrationNumber"), root.get("registrationNumber")),
                                        cb.equal(subRoleJoin.get("roleId"), Integer.parseInt(value))
                                ));
                        yield cb.exists(sub);
                    } catch (NumberFormatException e) {
                        yield null;
                    }
                }

                case "departmentname" -> {
                    Subquery<Integer> sub = query.subquery(Integer.class);
                    Root<Employee> subEmp = sub.from(Employee.class);
                    Join<Employee, JobAssignment> subJa = subEmp.join("jobAssignments", JoinType.INNER);
                    Join<JobAssignment, Department> subDept = subJa.join("department", JoinType.INNER);

                    LocalDate today = LocalDate.now();
                    sub.select(cb.literal(1))
                            .where(cb.and(
                                    cb.equal(subEmp.get("registrationNumber"), empJoin.get("registrationNumber")),
                                    cb.lessThanOrEqualTo(subJa.get("startDate"), today),
                                    cb.or(
                                            cb.isNull(subJa.get("endDate")),
                                            cb.greaterThanOrEqualTo(subJa.get("endDate"), today)
                                    ),
                                    cb.or(
                                            cb.like(cb.lower(subDept.get("name")), "%" + value.toLowerCase() + "%"),
                                            cb.like(cb.lower(subDept.get("description")), "%" + value.toLowerCase() + "%")
                                    )
                            ));
                    yield cb.exists(sub);
                }

                case "departmentid" -> {
                    try {
                        Subquery<Integer> sub = query.subquery(Integer.class);
                        Root<Employee> subEmp = sub.from(Employee.class);
                        Join<Employee, JobAssignment> subJa = subEmp.join("jobAssignments", JoinType.INNER);
                        Join<JobAssignment, Department> subDept = subJa.join("department", JoinType.INNER);

                        LocalDate today = LocalDate.now();
                        sub.select(cb.literal(1))
                                .where(cb.and(
                                        cb.equal(subEmp.get("registrationNumber"), empJoin.get("registrationNumber")),
                                        cb.lessThanOrEqualTo(subJa.get("startDate"), today),
                                        cb.or(
                                                cb.isNull(subJa.get("endDate")),
                                                cb.greaterThanOrEqualTo(subJa.get("endDate"), today)
                                        ),
                                        cb.equal(subDept.get("id"), Long.parseLong(value))
                                ));
                        yield cb.exists(sub);
                    } catch (NumberFormatException e) {
                        yield null;
                    }
                }

                default -> {
                    try {
                        yield cb.equal(root.get(fieldName), value);
                    } catch (IllegalArgumentException e) {
                        yield null;
                    }
                }
            };
        } catch (Exception e) {
            return null;
        }
    }
}
