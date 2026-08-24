package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.JobAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobAssignmentRepository extends JpaRepository<JobAssignment, Integer> {

    List<JobAssignment> findByEmployeeRegistrationNumber(String registrationNumber);

    List<JobAssignment> findByDepartmentId(Long departmentId);
}
