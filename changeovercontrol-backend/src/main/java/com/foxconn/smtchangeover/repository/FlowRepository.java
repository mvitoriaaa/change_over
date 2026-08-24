package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.model.Flow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FlowRepository extends
        JpaRepository<Flow, Long>,
        RevisionRepository<Flow, Long, Integer>,
        JpaSpecificationExecutor<Flow> {

    List<Flow> findByUseTo(UseToEnum useTo);

    List<Flow> findByUseToAndEnabledTrue(UseToEnum useTo);

    @Query("""
        SELECT f FROM Flow f
        LEFT JOIN FETCH f.registration r
        WHERE f.id = :id
        ORDER BY 
            CASE WHEN r.responsibility = 'APPROVE' THEN 0 ELSE 1 END ASC,
            r.position ASC
        """)
    Optional<Flow> findByIdWithOrderedRegistrations(@Param("id") Long id);

    Boolean existsFlowByTitle(String title);

    boolean existsByTitleAndUseToAndIdNot(String title, UseToEnum useTo, Long id);

    boolean existsByUseToAndTitle(UseToEnum useTo, String title);
}