package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRoleRepository extends JpaRepository<Role, Integer> {

    Optional<Role> findByInternalValue(String internalValue);

    @Query("SELECT DISTINCT r FROM Role r LEFT JOIN FETCH r.permissions rp LEFT JOIN FETCH rp.permission")
    List<Role> findAllWithPermissions();
}
