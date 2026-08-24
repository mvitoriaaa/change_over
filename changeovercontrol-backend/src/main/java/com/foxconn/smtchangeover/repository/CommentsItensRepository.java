package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistCommentsItens;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentsItensRepository extends JpaRepository<ChecklistCommentsItens, Long> {

    List<ChecklistCommentsItens> findByChecklistItensIdOrderByCreatedAtAsc(Long checklistItensId);
}
