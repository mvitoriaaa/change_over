package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.SubItens;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubItensRepository extends JpaRepository<SubItens, Long> {
    List<SubItens> findAllByChecklistItens_Id(Long checklistItemId);

    Optional<SubItens> findByIdAndChecklistItens_Id(Long id, Long checklistItensId);
}