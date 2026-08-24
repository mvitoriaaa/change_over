package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.UserRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserResgistrationRepository extends
        JpaRepository<UserRegistration, Long>,
        RevisionRepository<UserRegistration, Long, Integer>,
        JpaSpecificationExecutor<UserRegistration> {

    List<UserRegistration> findByFlowId(Long flowId);

    @Query("SELECT DISTINCT ur FROM UserRegistration ur " +
            "JOIN FETCH ur.user u " +
            "JOIN FETCH u.employee " +
            "LEFT JOIN FETCH ur.absenceSigns " +
            "WHERE ur.flow.id = :flowId")
    List<UserRegistration> findByFlowIdWithRelations(@Param("flowId") Long flowId);


}
