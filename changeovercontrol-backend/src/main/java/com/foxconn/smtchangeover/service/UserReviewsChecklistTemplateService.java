package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.dto.userReviewChecklist.UserReviewChecklistRejectDTO;
import com.foxconn.smtchangeover.dto.userReviewChecklist.UserReviewChecklistResponseDTO;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserReviewsChecklistTemplateService {
    private final ChecklistService checklistService;
    private final UserReviewChecklistService userReviewChecklistService;
    private final ChecklistNotificationService checklistNotificationService;

    public List<UserReviewChecklistResponseDTO> getAllUsersReviewChecklist(Long checklistId) {
        Checklist checklist = checklistService.getChecklistById(checklistId);

        List<UserReviewChecklist> usersReviewChecklist = userReviewChecklistService
                .getAllUsersReviewChecklistByFlowAndChecklist(checklist);

        List<UserReviewChecklistResponseDTO> usersReviewChecklistResponseDTOS = new ArrayList<>();

        usersReviewChecklist.forEach(userReviewChecklist -> {
            // Agora convertemos o TemporaryRegistration específico para AbsenceSign DTO
            List<AbsenceSignResponseWithRegistrationsDTO> absenceSigns =
                    convertTemporaryRegistrationToAbsenceSignDTO(userReviewChecklist.getTemporaryRegistration());

            usersReviewChecklistResponseDTOS.add(
                    UserReviewChecklistResponseDTO.builder()
                            .userRegistrationName(userReviewChecklist.getUser().getEmployee().getFullName())
                            .userRegistrationObservation(userReviewChecklist.getObservation())
                            .approvalUserRegistrationStatus(userReviewChecklist.getStatus())
                            .userRegistrationChangeStatusAt(userReviewChecklist.getUpdatedAt())
                            .responsibility(userReviewChecklist.getResponsibilty())
                            .userRegistration(userReviewChecklist.getUser().getUsername())
                            .absenceSigns(absenceSigns)
                            .build()
            );
        });

        return usersReviewChecklistResponseDTOS;
    }

    private List<AbsenceSignResponseWithRegistrationsDTO> convertTemporaryRegistrationToAbsenceSignDTO(
            TemporaryRegistration temporaryRegistration) {

        if (temporaryRegistration == null) {
            return new ArrayList<>();
        }

        AbsenceSign absenceSign = temporaryRegistration.getAbsenceSign();

        // Converte apenas este TemporaryRegistration específico
        TemporaryRegistrationDTO.Response tempRegDTO = TemporaryRegistrationDTO.Response.builder()
                .id(temporaryRegistration.getId())
                .user(UserDTO.Resume.builder()
                        .fullName(temporaryRegistration.getUser().getEmployee().getFullName())
                        .registrationNumber(temporaryRegistration.getUser().getRegistrationNumber())
                        .build())
                .createdAt(temporaryRegistration.getCreatedAt())
                .createdBy(temporaryRegistration.getCreatedBy())
                .updatedAt(temporaryRegistration.getUpdatedAt())
                .updatedBy(temporaryRegistration.getUpdatedBy())
                .build();

        AbsenceSignResponseWithRegistrationsDTO absenceSignDTO = AbsenceSignResponseWithRegistrationsDTO.builder()
                .id(absenceSign.getId())
                .startDate(absenceSign.getStartDate())
                .endDate(absenceSign.getEndDate())
                .createdAt(absenceSign.getCreatedAt())
                .createdBy(absenceSign.getCreatedBy())
                .updatedAt(absenceSign.getUpdatedAt())
                .updatedBy(absenceSign.getUpdatedBy())
                .temporaryRegistrations(List.of(tempRegDTO)) // Apenas este substituto específico
                .build();

        return List.of(absenceSignDTO);
    }


    @Transactional
    public void executeApprove(Long checklistId) {
        Checklist checklist = checklistService.getChecklistById(checklistId);
        User currentUser = User.getLoggedUser();
        assert currentUser != null;

        UserApprovalInfo approvalInfo = checkUserCanValidate(checklist, currentUser);
        if (!approvalInfo.canApprove()) {
            throw new IllegalStateException("Usuário não tem permissão para aprovar este checklist");
        }
        userReviewChecklistService.userReviewApproveChecklistWithSubstitute(
                checklist,
                approvalInfo.approvalUser(),
                approvalInfo.isSubstitute() ? currentUser.getRegistrationNumber() : null
        );

        approvalChecklist(checklist);

        try {
            checklistNotificationService.invalidateLinkForUser(
                    currentUser.getUsername(),
                    checklist.getId(),
                    ChecklistAprovStatus.APPROVED.name()
            );
        } catch (Exception e) {
            log.error("DISABLE LINK FALIED", e);
        }
    }

    @Transactional
    public void executeReject(UserReviewChecklistRejectDTO userReviewChecklistRejectDTO) {
        Checklist checklist = checklistService.getChecklistById(userReviewChecklistRejectDTO.getChecklistId());
        User currentUser = User.getLoggedUser();
        assert currentUser != null;

        UserApprovalInfo approvalInfo = checkUserCanValidate(checklist, currentUser);

        if (!approvalInfo.canApprove()) {
            throw new IllegalStateException("Usuário não tem permissão para rejeitar este checklist");
        }

        userReviewChecklistService.userReviewRejectChecklistWithSubstitute(
                userReviewChecklistRejectDTO.getJustification(),
                checklist,
                approvalInfo.approvalUser(),
                approvalInfo.isSubstitute() ? currentUser.getRegistrationNumber() : null
        );

        approvalChecklist(checklist);

        try {
            checklistNotificationService.invalidateLinkForUser(
                    currentUser.getUsername(),
                    checklist.getId(),
                    ChecklistAprovStatus.REJECTED.name()
            );
        } catch (Exception e) {
            log.error("DISABLE LINK FAILED", e);
        }
    }

    private record UserApprovalInfo(boolean canApprove, boolean isSubstitute, User approvalUser) {
    }

    private UserApprovalInfo checkUserCanValidate(Checklist checklist, User currentUser) {
        List<UserReviewChecklist> reviews = userReviewChecklistService.getAllUsersReviewChecklistByFlowAndChecklist(checklist);

        for (UserReviewChecklist review : reviews) {
            if (review.getResponsibilty() != UserResponsibility.APPROVE) continue;

            if (review.getUser().getUsername().equals(currentUser.getUsername())) {
                return new UserApprovalInfo(true, false, review.getUser());
            }

            if (review.getTemporaryRegistration() != null
                    && review.getTemporaryRegistration().getUser().getUsername().equals(currentUser.getUsername())) {
                return new UserApprovalInfo(true, true, review.getUser());
            }
        }

        return new UserApprovalInfo(false, false, null);
    }

    private void approvalChecklist(Checklist checklist) {
        if (userReviewChecklistService.existsPendingUserReviewProcess(checklist)) return;

        boolean isEveryUserApproved = userReviewChecklistService.isAllUsersReviewAgree(checklist);

        if (isEveryUserApproved) {
            checklistService.approveChecklist(checklist.getId());
        } else {
            checklistService.rejectChecklist(checklist.getId());
        }
    }

}