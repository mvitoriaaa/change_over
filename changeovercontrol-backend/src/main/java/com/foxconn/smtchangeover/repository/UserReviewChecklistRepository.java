package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserReviewChecklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserReviewChecklistRepository
        extends
        JpaRepository<UserReviewChecklist, Long>,
        RevisionRepository<UserReviewChecklist, Long, Integer>,
        JpaSpecificationExecutor<UserReviewChecklist> {

    @Query(
            "SELECT COUNT(ur) > 0 FROM UserReviewChecklist ur " +
                    "WHERE ur.flow = :flow " +
                    "AND ur.checklist = :checklist " +
                    "AND ur.user = :user "
    )
    boolean isUserReviewChecklist(@Param("flow") Flow flow, @Param("checklist") Checklist checklist, @Param("user") User user);

    UserReviewChecklist getUserReviewByChecklistAndFlowAndUser(Checklist checklist, Flow flow, User user);

    @Query("SELECT COUNT(f) > 0 FROM UserReviewChecklist f " +
            "WHERE f.flow = :flow " +
            "AND f.checklist = :checklist " +
            "AND f.responsibilty = com.foxconn.smtchangeover.enums.UserResponsibility.APPROVE " +
            "AND f.status = com.foxconn.smtchangeover.enums.UserReviewChecklistStatus.PENDING")
    boolean existsPendingUserReviewProcess(@Param("flow") Flow flow, @Param("checklist") Checklist checklist);

    @Query("SELECT COUNT(f) = 0 FROM UserReviewChecklist f " +
            "WHERE f.checklist = :checklist " +
            "AND f.flow = :flow " +
            "AND f.responsibilty = com.foxconn.smtchangeover.enums.UserResponsibility.APPROVE " +
            "AND f.status <> com.foxconn.smtchangeover.enums.UserReviewChecklistStatus.APPROVED")
    boolean isAllUsersReviewAgree(@Param("checklist") Checklist checklist, @Param("flow") Flow flow);

    List<UserReviewChecklist> findAllByChecklistAndFlow(Checklist checklist, Flow flow);

    List<UserReviewChecklist> findAllByChecklist(Checklist checklist);

    @Query("SELECT ur FROM UserReviewChecklist ur WHERE ur.checklist = :checklist AND ur.user = :user")
    Optional<UserReviewChecklist> findByChecklistAndUser(
            @Param("checklist") Checklist checklist,
            @Param("user") User user
    );

    @Query("SELECT COUNT(f) > 0 FROM UserReviewChecklist f " +
            "WHERE f.checklist = :checklist " +
            "AND f.responsibilty = com.foxconn.smtchangeover.enums.UserResponsibility.APPROVE " +
            "AND f.status = com.foxconn.smtchangeover.enums.UserReviewChecklistStatus.PENDING")
    boolean existsPendingByChecklist(@Param("checklist") Checklist checklist);

    @Query("SELECT COUNT(f) = 0 FROM UserReviewChecklist f " +
            "WHERE f.checklist = :checklist " +
            "AND f.responsibilty = com.foxconn.smtchangeover.enums.UserResponsibility.APPROVE " +
            "AND f.status <> com.foxconn.smtchangeover.enums.UserReviewChecklistStatus.APPROVED")
    boolean isAllApprovedByChecklist(@Param("checklist") Checklist checklist);
}