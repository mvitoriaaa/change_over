package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.AbsenceSign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface AbsenceSignRepository  extends
        JpaRepository<AbsenceSign, Long>,
        RevisionRepository<AbsenceSign, Long, Integer>,
        JpaSpecificationExecutor<AbsenceSign> {
    boolean existsByUserRegistrationIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(Long userRegistrationId, LocalDate startDate, LocalDate endDate);

    boolean existsByIdNotAndUserRegistrationIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(Long id, Long userRegistrationId, LocalDate startDate, LocalDate endDate);

}
