package com.foxconn.smtchangeover.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RoleDTO")
public class RoleDTO {
    private Integer roleId;
    private String displayName;
    private String internalValue;
    private List<RolePermissionDTO> permissions;
    private ChangeOverModuleDTO module;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "RolePermissionDTO")
    public static class RolePermissionDTO {
        private String permissionId;
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "RolePermissionDTO")
    public static class RoleResumeDTO {
        private Integer roleId;
        private String displayName;
        private String internalValue;
        private List<RolePermissionDTO> permissions;
    }
}
