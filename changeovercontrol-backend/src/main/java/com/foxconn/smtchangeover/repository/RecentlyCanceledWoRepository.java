package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.RecentlyCanceledWo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface RecentlyCanceledWoRepository extends JpaRepository<RecentlyCanceledWo, Long> {
    void deleteByCanceledAtBefore(LocalDateTime cutoffDate);
}