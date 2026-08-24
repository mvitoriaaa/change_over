package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, String> {
}
