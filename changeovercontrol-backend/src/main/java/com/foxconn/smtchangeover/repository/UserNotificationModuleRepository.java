package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserNotificationModule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserNotificationModuleRepository extends JpaRepository<UserNotificationModule, Long> {

    @Query("""
            SELECT DISTINCT unm.user FROM UserNotificationModule unm
            JOIN FETCH unm.user.employee
            JOIN unm.notificationModule nm
            JOIN nm.module m
            WHERE m.internalValue = :moduleInternalValue
            """)
    List<User> findUsersByModuleInternalValue(@Param("moduleInternalValue") String moduleInternalValue);

    @Query("SELECT unm.notificationModule.module.id FROM UserNotificationModule unm WHERE unm.user.registrationNumber = :registrationNumber")
    List<Long> findModuleIdsByUserRegistrationNumber(@Param("registrationNumber") String registrationNumber);

    @Modifying
    @Query("DELETE FROM UserNotificationModule unm WHERE unm.user.registrationNumber = :registrationNumber")
    void deleteByUserRegistrationNumber(@Param("registrationNumber") String registrationNumber);
}
