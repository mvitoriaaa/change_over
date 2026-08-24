package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.NotificationModules;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NotificationModulesRepository extends JpaRepository<NotificationModules, Long> {

    @Query(value = "SELECT module_id FROM notification_modules", nativeQuery = true)
    List<Long> findAllModuleIds();

    Optional<NotificationModules> findByModule_Id(Long moduleId);
}
