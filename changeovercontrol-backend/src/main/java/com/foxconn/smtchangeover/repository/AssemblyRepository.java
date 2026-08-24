package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Assembly;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssemblyRepository extends
        JpaRepository<Assembly, Long>,
        RevisionRepository<Assembly, Long, Integer>,
        JpaSpecificationExecutor<Assembly> {

    @NotNull
    @EntityGraph(attributePaths = {"workOrder"})
    Page<Assembly> findAll(Specification<Assembly> spec, @NotNull Pageable pageable);

    Optional<Assembly> findByWorkOrderId(Long workOrderId);

    boolean existsByWorkOrderId(Long workOrderId);

    @Query("SELECT a FROM Assembly a JOIN a.workOrder wo WHERE wo.partNumber = :partNumber")
    List<Assembly> findAllByWorkOrderPartNumber(@Param("partNumber") String partNumber);

    @Query("SELECT DISTINCT wo.partNumber FROM Assembly a JOIN a.workOrder wo WHERE wo.status = 'IN_PROGRESS' AND a.materialReceivedPercentage > 0 ORDER BY wo.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    @Query("SELECT DISTINCT wo.smtLine FROM Assembly a JOIN a.workOrder wo WHERE wo.status = 'IN_PROGRESS' AND a.materialReceivedPercentage > 0 ORDER BY wo.smtLine ASC")
    List<String> findAllDistinctSmtLines();
}
