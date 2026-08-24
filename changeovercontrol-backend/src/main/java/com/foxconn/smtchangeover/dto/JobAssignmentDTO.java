package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

public class JobAssignmentDTO {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "JobAssignmentRequest")
    public static class Request {
        private String registrationNumber;
        private Long departmentId;
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "JobAssignmentResponse")
    public static class Response {
        private Integer assignmentId;
        private String registrationNumber;
        private String employeeFullName;
        private DepartmentDTO department;
        private LocalDate startDate;
        private LocalDate endDate;
    }
}
