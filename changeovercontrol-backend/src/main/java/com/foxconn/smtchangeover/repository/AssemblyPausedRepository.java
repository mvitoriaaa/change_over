package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Assembly;
import com.foxconn.smtchangeover.model.AssemblyPaused;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssemblyPausedRepository extends
        JpaRepository<AssemblyPaused, Long>,
        RevisionRepository<AssemblyPaused, Long, Integer>,
        JpaSpecificationExecutor<AssemblyPaused> {

    Optional<AssemblyPaused> findTopByAssemblyAndResumedAtIsNull(Assembly assembly);

    Optional<AssemblyPaused> findTopByAssemblyAndResumedAtIsNotNullOrderByIdDesc(Assembly assembly);
}