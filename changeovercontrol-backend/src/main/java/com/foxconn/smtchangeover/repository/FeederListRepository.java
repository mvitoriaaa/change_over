package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.FeederList;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeederListRepository extends
        JpaRepository<FeederList, Long>,
        RevisionRepository<FeederList, Long, Integer>,
        JpaSpecificationExecutor<FeederList> {

    @NotNull
    @EntityGraph(attributePaths = {"file", "user", "bom", "workOrders"})
    Page<FeederList> findAll(Specification<FeederList> spec, @NotNull Pageable pageable);

    int countFeederListByPartNumber(String partNumber);

    List<FeederList> findAllByPartNumber(String partNumber);
    List<FeederList> findAllByPartNumberOrderByCreatedAtAsc(String partNumber);

    @Query("SELECT DISTINCT fl.partNumber FROM FeederList fl ORDER BY fl.partNumber ASC")
    List<String> findAllDistinctPartNumbers();
}