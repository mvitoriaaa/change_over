package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Checklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChecklistRepository extends
        JpaRepository<Checklist, Long>,
        RevisionRepository<Checklist, Long, Integer>,
        JpaSpecificationExecutor<Checklist> {

    boolean existsByTemplateName(String templateName);

    Optional<Checklist> findByTemplateName(String templateName);

    @Query("SELECT c FROM Checklist c " +
            "WHERE c.enable = true " +
            "AND c.status = com.foxconn.smtchangeover.enums.ChecklistAprovStatus.APPROVED "
    )
    List<Checklist> findApprovedTemplate();

    @Query("SELECT DISTINCT c.templateName FROM Checklist c WHERE c.enable = :enable ORDER BY c.templateName")
    List<String> findDistinctTemplateNames(@Param("enable") boolean enable);
}
