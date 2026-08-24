package com.foxconn.smtchangeover.dto.userReviewChecklist;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.enums.UserReviewChecklistStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserReviewChecklistResponseDTO {
    @JsonProperty("name")
    private String userRegistrationName;

    @JsonProperty("userRegistration")
    private String userRegistration;

    @JsonProperty("observation")
    private String userRegistrationObservation;

    @JsonProperty("status")
    @Enumerated(EnumType.STRING)
    private UserReviewChecklistStatus approvalUserRegistrationStatus;

    @JsonProperty("responsibility")
    @Enumerated(EnumType.STRING)
    private UserResponsibility responsibility;

    @JsonProperty("validateAt")
    private LocalDateTime userRegistrationChangeStatusAt;

    @JsonProperty("absenceSigns")
    private List<AbsenceSignResponseWithRegistrationsDTO> absenceSigns;
}