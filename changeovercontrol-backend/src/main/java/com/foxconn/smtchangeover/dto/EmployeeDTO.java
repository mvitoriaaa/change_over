package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

public class EmployeeDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private String registrationNumber;
        private String fullName;
        private String corporatePhoneNumber;
        private String corporateEmail;
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "EmployeeRequest")
    public static class Request extends Base {
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "EmployeeResponse")
    public static class Response extends Base {
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "EmployeeUpdate")
    public static class Update {
        private String fullName;
        private String corporatePhoneNumber;
        private String corporateEmail;
    }
}
