package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

public class UserDTO {

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    public static class Base {
        private String fullName;
        @Pattern(regexp = "^\\d+$", message = "This field must contain only numbers")
        private String corporatePhoneNumber;
        @Pattern(regexp = "^\\d+$", message = "This field must contain only numbers")
        private String registrationNumber;
        private String corporateEmail;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "UserRoleRequest")
    public static class UserRoleRequest {
        private Integer roleId;
        private Long moduleId;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserRequest")
    public static class Request extends Base {
        private List<Long> departmentIdList;
        private List<UserRoleRequest> roles;
        private String defaultLanguage;
        private List<Long> notificationModuleIds;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserResponse")
    public static class Response extends Base {
        private String registrationNumber;
        private UserStatus status;
        private LocalDateTime lastLoginAt;
        private List<RoleDTO> roles;
        private List<String> userRoles;
        private List<DepartmentDTO> departments;
        private String defaultLanguage;
        private boolean hasPassword;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserResume")
    public static class Resume extends Base {
        private String registrationNumber;
        private List<DepartmentDTO> departments;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserUpdate")
    public static class Update extends Base {
        private List<Long> departmentIdList;
        private List<UserRoleRequest> roles;
        private String defaultLanguage;
        private List<Long> notificationModuleIds;
    }

    @Data
    @RequiredArgsConstructor
    @SuperBuilder
    @Schema(name = "UserUpdateStatus")
    public static class UpdateStatus {
        private UserStatus status;
    }
}
