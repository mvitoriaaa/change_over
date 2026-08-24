package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.WorkOrderLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkOrderLocationRepository extends JpaRepository<WorkOrderLocation, Long> {
}