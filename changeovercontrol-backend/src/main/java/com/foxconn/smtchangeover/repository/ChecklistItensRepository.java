package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistItens;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChecklistItensRepository extends
        JpaRepository<ChecklistItens, Long>,
        RevisionRepository<ChecklistItens, Long, Integer>,
        JpaSpecificationExecutor<ChecklistItens> {

    List<ChecklistItens> findAllByChecklist_Id(Long checklistId);
}