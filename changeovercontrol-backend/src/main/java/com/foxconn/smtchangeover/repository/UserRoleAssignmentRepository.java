package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRole, Long> {
    void deleteByUser(User user);
}
