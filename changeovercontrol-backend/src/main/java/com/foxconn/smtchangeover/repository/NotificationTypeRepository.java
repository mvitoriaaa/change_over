package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationTypeRepository extends JpaRepository<NotificationType, Long> {
    Optional<NotificationType> findByCode(String code);
    boolean existsByCode(String code);
}
