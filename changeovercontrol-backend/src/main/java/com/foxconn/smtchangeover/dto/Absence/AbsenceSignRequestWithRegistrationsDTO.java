package com.foxconn.smtchangeover.dto.Absence;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AbsenceSignRequestWithRegistrations")
public class AbsenceSignRequestWithRegistrationsDTO {
    private LocalDate startDate;
    private LocalDate endDate;
    private Long registrationId;
    private List<String> temporaryRegistrationsNumbers;
}