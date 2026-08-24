package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;

import java.util.List;

public interface EmployeeRepository extends
        JpaRepository<Employee, String>,
        RevisionRepository<Employee, String, Integer>,
        JpaSpecificationExecutor<Employee> {

    List<Employee> findByFullNameContainingIgnoreCase(String fullName);

    boolean existsByRegistrationNumber(String registrationNumber);
}
