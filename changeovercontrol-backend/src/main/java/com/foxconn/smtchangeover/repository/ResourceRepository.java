package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {

    Page<Resource> findByDescriptionContainingIgnoreCaseAndEnableTrue(String description, Pageable pageable);

    Page<Resource> findByDescriptionContainingIgnoreCaseAndEnableFalse(String description, Pageable pageable);

    List<Resource> findByEnableTrue();
}