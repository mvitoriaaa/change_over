package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

public class UserRegistrationDTO {
    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private Integer position;
        private UserResponsibility responsibility;
        private Integer delayMinutes;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserRegistrationRequest")
    public static class Request extends Base{
        private String registrationNumber;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserRegistrationResponse")
    public static class Response extends Base {
        private Long id;
        private UserDTO.Resume user;
        private List<AbsenceSignResponseWithRegistrationsDTO> absenceSigns;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserRegistrationUpdate")
    public static class Update extends Request {
        private Long id;
    }

}
