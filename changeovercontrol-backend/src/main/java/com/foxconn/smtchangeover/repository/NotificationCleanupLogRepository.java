package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.NotificationCleanupLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationCleanupLogRepository extends JpaRepository<NotificationCleanupLog, Long> {

    Page<NotificationCleanupLog> findAllByOrderByExecutedAtDesc(Pageable pageable);
}
