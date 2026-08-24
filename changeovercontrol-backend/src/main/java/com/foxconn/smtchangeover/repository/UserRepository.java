package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends
        JpaRepository<User, String>,
        RevisionRepository<User, String, Integer>,
        JpaSpecificationExecutor<User> {

    // registrationNumber is the employee number and also the PK (findById works as findByRegistrationNumber)
    boolean existsByRegistrationNumber(String registrationNumber);

    @Query("SELECT DISTINCT u FROM User u JOIN FETCH u.employee JOIN u.roles ur JOIN ur.role r WHERE r.internalValue = 'ADMIN'")
    List<User> findAllAdminUsers();

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.employee
            JOIN u.roles ur
            JOIN ur.module m
            WHERE m.internalValue = :moduleValue
            """)
    List<User> findUsersWithModuleAccess(@Param("moduleValue") String moduleValue);

    @Query(
            value = "SELECT * FROM users WHERE registration_number = :registrationNumber COLLATE SQL_Latin1_General_CP1_CS_AS",
            nativeQuery = true
    )
    Optional<User> findByRegistrationNumberCaseSensitive(@Param("registrationNumber") String registrationNumber);
}
