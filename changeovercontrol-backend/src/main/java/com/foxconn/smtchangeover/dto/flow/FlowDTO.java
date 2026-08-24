package com.foxconn.smtchangeover.dto.flow;

import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

public class FlowDTO {
    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private String title;
        private Boolean sequential;
        private UseToEnum useTo;
        private Boolean enabled;
        private Boolean sendWhatsapp;
        private Boolean sendEmail;
        private String whatsappGroupId;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "FlowResponse")
    public static class Response extends Base {
        private Long id;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String createdBy;
        private String updatedBy;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "FlowResponseWithItems")
    public static class ResponseWithItems extends Response {
        private List<UserRegistrationDTO.Response> registration;
    }
}