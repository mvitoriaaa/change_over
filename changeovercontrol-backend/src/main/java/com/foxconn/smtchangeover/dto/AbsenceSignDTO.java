package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class AbsenceSignDTO {
    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "AbsenceSignRequest")
    public static class Request extends Base{
        private Long registrationId;
    }


    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "AbsenceSignResponse")
    public static class Response extends Base {
        private Long id;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "AbsenceSignUpdate")
    public static class Update extends Base {
        private Long id;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "AbsenceSignUpdateWithRegistrations")
    public static class UpdateWithRegistrations extends Update {
        private List<String> temporaryRegistrationsNumbers;
    }
}
