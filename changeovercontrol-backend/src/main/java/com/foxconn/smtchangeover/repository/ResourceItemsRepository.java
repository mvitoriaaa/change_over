package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ResourceItems;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceItemsRepository extends JpaRepository<ResourceItems, Long> {
    List<ResourceItems> findAllByChecklistItens_Id(Long checklistItensId);
}