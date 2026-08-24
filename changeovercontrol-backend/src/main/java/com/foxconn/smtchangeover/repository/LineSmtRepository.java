package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.LineSmt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LineSmtRepository extends
        JpaRepository<LineSmt, Long>,
        RevisionRepository<LineSmt, Long, Integer>,
        JpaSpecificationExecutor<LineSmt> {

    Optional<LineSmt> findByName(String name);

    boolean existsByName(String name);
}
