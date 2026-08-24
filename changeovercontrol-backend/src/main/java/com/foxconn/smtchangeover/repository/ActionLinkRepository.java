package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.NotificationContextType;
import com.foxconn.smtchangeover.model.ActionLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ActionLinkRepository extends JpaRepository<ActionLink, Long> {

    Optional<ActionLink> findByToken(String token);

    Optional<ActionLink> findFirstByRecipientIdAndUsedAtIsNull(Long recipientId);

    @Query("""
            SELECT a FROM ActionLink a
            JOIN a.recipient r
            JOIN r.notification n
            JOIN r.employee e
            WHERE n.contextType = :contextType
            AND n.contextId = :contextId
            AND e.registrationNumber = :employeeId
            AND a.usedAt IS NULL
            """)
    List<ActionLink> findActiveByContextAndEmployee(
            @Param("contextType") NotificationContextType contextType,
            @Param("contextId") Long contextId,
            @Param("employeeId") String employeeId
    );

    @Query("""
            SELECT a FROM ActionLink a
            JOIN a.recipient r
            JOIN r.notification n
            JOIN r.employee e
            WHERE n.contextType = :contextType
            AND n.contextId = :contextId
            AND e.registrationNumber IN :employeeIds
            AND a.usedAt IS NULL
            """)
    List<ActionLink> findActiveByContextAndEmployees(
            @Param("contextType") NotificationContextType contextType,
            @Param("contextId") Long contextId,
            @Param("employeeIds") List<String> employeeIds
    );
}
