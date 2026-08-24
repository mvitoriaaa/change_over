package com.foxconn.smtchangeover.dto.Absence;

import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AbsenceSignResponseWithRegistrationsDTO")
public class AbsenceSignResponseWithRegistrationsDTO {
    private Long id;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private List<TemporaryRegistrationDTO.Response> temporaryRegistrations;
}