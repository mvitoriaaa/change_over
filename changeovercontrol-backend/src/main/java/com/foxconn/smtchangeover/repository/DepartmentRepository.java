package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;

import java.time.LocalDate;
import java.util.List;

public interface DepartmentRepository extends
        JpaRepository<Department, Long>,
        RevisionRepository<Department, Long, Integer>,
        JpaSpecificationExecutor<Department> {

    @Query("""
            SELECT DISTINCT d FROM Department d
            JOIN d.jobAssignments ja
            WHERE ja.startDate <= :today
              AND (ja.endDate IS NULL OR ja.endDate >= :today)
            """)
    List<Department> findAllWithActiveAssignments(LocalDate today);
}
