package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FilterTerms;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class BomFilterSpecification {

    public static Specification<Bom> currentBomForFeederList(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {

            Optional<Predicate> searchPredicateOpt = createSearchPredicate(root, query, builder, filters);

            if (searchPredicateOpt.isPresent()) {
                return searchPredicateOpt.get();
            }

            List<Predicate> predicates = Stream.of(
                            createMostRecentOrphanBomPredicate(root, query, builder, filters),
                            createDateRangePredicate(root, query, builder, startDate, endDate)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Bom> currentBomFilters(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        FilterTerms.ensureAllTermsAreValid(filters);

        return (root, query, builder) -> {

            Optional<Predicate> searchPredicateOpt = createSearchPredicate(root, query, builder, filters);

            if (searchPredicateOpt.isPresent()) {
                return searchPredicateOpt.get();
            }

            List<Predicate> predicates = Stream.of(
                            createMostRecentBomPredicate(root, query, builder, filters),
                            createDateRangePredicate(root, query, builder, startDate, endDate)
                    )
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .toList();

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Optional<Predicate> createMostRecentBomPredicate(
            Root<Bom> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros
    ) {
        List<String> partNumbers = GenericSpecification.extractValuesFromFilter(filtros, FilterTerms.PART_NUMBER);

        List<Predicate> predicates = new ArrayList<>();

        if (!partNumbers.isEmpty()) {
            predicates.add(root.get(FilterTerms.PART_NUMBER.getEntityField()).in(partNumbers));
        }

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);
        Root<Bom> subRoot = subquery.from(Bom.class);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(FilterTerms.CREATION_BOM.getEntityField())));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));

        predicates.add(builder.equal(root.get(FilterTerms.CREATION_BOM.getEntityField()), subquery));

        return Optional.of(builder.and(predicates.toArray(new Predicate[0])));
    }

    private static Optional<Predicate> createMostRecentOrphanBomPredicate(
            Root<Bom> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filtros
    ) {
        Optional<Predicate> isLatestBomOpt = createMostRecentBomPredicate(root, query, builder, filtros);

        if (isLatestBomOpt.isEmpty()) {
            return Optional.empty();
        }

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(isLatestBomOpt.get());

        Subquery<Integer> feederCheckSub = query.subquery(Integer.class);
        Root<FeederList> feederRoot = feederCheckSub.from(FeederList.class);
        feederCheckSub.select(builder.literal(1));

        feederCheckSub.where(
                builder.equal(feederRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())),
                builder.greaterThanOrEqualTo(feederRoot.get(FilterTerms.CREATION_BOM.getEntityField()), root.get(FilterTerms.CREATION_BOM.getEntityField()))
        );

        predicates.add(builder.not(builder.exists(feederCheckSub)));

        return Optional.of(builder.and(predicates.toArray(new Predicate[0])));
    }

    /* --- Filtro por Date --- */
    private static Optional<Predicate> createDateRangePredicate(
            Root<Bom> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {

        Optional<Predicate> dateRangePredicate = GenericSpecification.buildDateRangePredicate(
                root,
                builder,
                FilterTerms.CREATION_BOM,
                startDate,
                endDate
        );

        if (dateRangePredicate.isEmpty()) {
            return Optional.empty();
        }

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);

        Root<Bom> subRoot = subquery.from(Bom.class);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(FilterTerms.CREATION_BOM.getEntityField())));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));

        Predicate isLatestPredicate = builder.equal(root.get(FilterTerms.CREATION_BOM.getEntityField()), subquery);

        return Optional.of(builder.and(dateRangePredicate.get(), isLatestPredicate));
    }

    private static Optional<Predicate> createSearchPredicate(
            Root<Bom> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder,
            MultiValueMap<String, String> filters
    ) {
        List<String> keyword = GenericSpecification.extractValuesFromFilter(filters, FilterTerms.KEY_WORD);

        if (keyword.isEmpty()) {
            return Optional.empty();
        }
        String likeTerm = "%" + keyword.getFirst().toLowerCase() + "%";

        Predicate likePartNumber = builder.like(builder.lower(root.get(FilterTerms.PART_NUMBER.getEntityField())), likeTerm);
        Predicate likeGroup = builder.like(builder.lower(builder.coalesce(root.get("groups"), "")), likeTerm);
        Predicate likePredicate = builder.or(likePartNumber, likeGroup);

        Subquery<LocalDateTime> subquery = query.subquery(LocalDateTime.class);
        Root<Bom> subRoot = subquery.from(Bom.class);

        subquery.select(builder.greatest(subRoot.<LocalDateTime>get(FilterTerms.CREATION_BOM.getEntityField())));

        subquery.where(builder.equal(subRoot.get(FilterTerms.PART_NUMBER.getEntityField()), root.get(FilterTerms.PART_NUMBER.getEntityField())));

        Predicate isLatestPredicate = builder.equal(root.get(FilterTerms.CREATION_BOM.getEntityField()), subquery);

        return Optional.of(builder.and(likePredicate, isLatestPredicate));
    }
}