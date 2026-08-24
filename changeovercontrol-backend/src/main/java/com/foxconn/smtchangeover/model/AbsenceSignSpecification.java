package com.foxconn.smtchangeover.model;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AbsenceSignSpecification {
    public static Specification<AbsenceSign> withFilters(Long userRegistrationId, String keyword, MultiValueMap<String, String> filters) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter by userRegistrationId 
            if (userRegistrationId != null) {
                Join<AbsenceSign, UserRegistration> userRegistrationJoin = root.join("userRegistration");
                predicates.add(criteriaBuilder.equal(userRegistrationJoin.get("id"), userRegistrationId));
            }

            // Filter by keyword (name and register in temporaryRegistrations)
            if (StringUtils.hasText(keyword)) {
                Join<AbsenceSign, TemporaryRegistration> tempRegistrationJoin = root.join("temporaryRegistrations", JoinType.LEFT);

                Predicate namePredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(tempRegistrationJoin.get("name")),
                        "%" + keyword.toLowerCase() + "%"
                );

                Predicate registerPredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(tempRegistrationJoin.get("register")),
                        "%" + keyword.toLowerCase() + "%"
                );

                predicates.add(criteriaBuilder.or(namePredicate, registerPredicate));
            }

            // Apply dynamic filters
            if (filters != null && !filters.isEmpty()) {
                for (String field : filters.keySet()) {
                    List<String> values = filters.get(field);
                    if (values == null || values.isEmpty()) continue;

                    String value = values.get(0); // Get first value
                    if (!StringUtils.hasText(value)) continue;

                    switch (field) {
                        case "whatsapp":
                        case "email":
                            // Filters in temporaryRegistrations
                            Join<AbsenceSign, TemporaryRegistration> tempRegJoin = root.join("temporaryRegistrations", JoinType.LEFT);

                            predicates.add(criteriaBuilder.like(
                                    criteriaBuilder.lower(tempRegJoin.get(field)),
                                    "%" + value.toLowerCase() + "%"
                            ));
                            break;

                        case "startDate":
                            try {
                                LocalDateTime startDate = LocalDateTime.parse(value);
                                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                                        root.get("startDate"), startDate
                                ));
                            } catch (DateTimeParseException e) {
                                // Ignore if unable to parse date
                            }
                            break;

                        case "endDate":
                            try {
                                LocalDateTime endDate = LocalDateTime.parse(value);
                                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                                        root.get("endDate"), endDate
                                ));
                            } catch (DateTimeParseException e) {
                                // Ignore if unable to parse date
                            }
                            break;

                        default:
                            // For other fields in AbsenceSign entity
                            try {
                                // Try to apply as string (LIKE)
                                predicates.add(criteriaBuilder.like(
                                        criteriaBuilder.lower(root.get(field).as(String.class)),
                                        "%" + value.toLowerCase() + "%"
                                ));
                            } catch (IllegalArgumentException e) {
                                try {
                                    // If fails, try as equals
                                    predicates.add(criteriaBuilder.equal(root.get(field), value));
                                } catch (IllegalArgumentException ex) {
                                    // Field doesn't exist in entity, ignore
                                }
                            }
                            break;
                    }
                }
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}