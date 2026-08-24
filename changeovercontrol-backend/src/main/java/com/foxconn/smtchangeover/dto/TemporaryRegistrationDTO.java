package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

public class TemporaryRegistrationDTO {
    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "TemporaryRegistrationRequest")
    public static class Request {
        private List<String> registrationNumbers;
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "TemporaryRegistrationResponse")
    public static class Response {
        private Long id;
        private UserDTO.Resume user;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "TemporaryRegistrationUpdate")
    public static class Update {
        private Long id;
        private List<String> registrationNumbers;
    }
}
