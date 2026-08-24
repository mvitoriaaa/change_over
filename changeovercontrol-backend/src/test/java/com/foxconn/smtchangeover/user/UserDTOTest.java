package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserDTO tests")
class UserDTOTest {

    @Test
    @DisplayName("Request builds with all fields")
    void shouldBuildRequestWithAllFields() {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .corporatePhoneNumber("92988000001")
                .defaultLanguage("pt-BR")
                .departmentIdList(List.of(1L, 2L))
                .roles(List.of(
                        new UserDTO.UserRoleRequest(1, 1L),
                        new UserDTO.UserRoleRequest(2, 1L)
                ))
                .build();

        assertThat(request.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(request.getFullName()).isEqualTo("John Doe");
        assertThat(request.getCorporateEmail()).isEqualTo("john@foxconn.com");
        assertThat(request.getCorporatePhoneNumber()).isEqualTo("92988000001");
        assertThat(request.getDefaultLanguage()).isEqualTo("pt-BR");
        assertThat(request.getDepartmentIdList()).containsExactly(1L, 2L);
        assertThat(request.getRoles()).hasSize(2);
        assertThat(request.getRoles().get(0).getRoleId()).isEqualTo(1);
        assertThat(request.getRoles().get(0).getModuleId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Request allows null lists")
    void shouldAllowNullListsInRequest() {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .build();

        assertThat(request.getDepartmentIdList()).isNull();
        assertThat(request.getRoles()).isNull();
    }

    @Test
    @DisplayName("Update builds with all fields")
    void shouldBuildUpdateWithAllFields() {
        UserDTO.Update update = UserDTO.Update.builder()
                .fullName("Jane Doe")
                .corporateEmail("jane@foxconn.com")
                .corporatePhoneNumber("92988000002")
                .defaultLanguage("en-US")
                .departmentIdList(List.of(3L))
                .roles(List.of(new UserDTO.UserRoleRequest(2, 1L)))
                .build();

        assertThat(update.getFullName()).isEqualTo("Jane Doe");
        assertThat(update.getCorporateEmail()).isEqualTo("jane@foxconn.com");
        assertThat(update.getDefaultLanguage()).isEqualTo("en-US");
        assertThat(update.getDepartmentIdList()).containsExactly(3L);
        assertThat(update.getRoles()).hasSize(1);
        assertThat(update.getRoles().get(0).getRoleId()).isEqualTo(2);
    }

    @Test
    @DisplayName("UpdateStatus builds with status")
    void shouldBuildUpdateStatus() {
        UserDTO.UpdateStatus updateStatus = UserDTO.UpdateStatus.builder()
                .status(UserStatus.INACTIVE)
                .build();

        assertThat(updateStatus.getStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    @DisplayName("Response builds with all fields")
    void shouldBuildResponseWithAllFields() {
        LocalDateTime now = LocalDateTime.now();
        RoleDTO role = RoleDTO.builder()
                .roleId(1)
                .displayName("Admin")
                .internalValue("ROLE_ADMIN")
                .permissions(List.of(RoleDTO.RolePermissionDTO.builder()
                        .permissionId("SYS_CTRL")
                        .description("Full control")
                        .build()))
                .build();

        DepartmentDTO dept = DepartmentDTO.builder()
                .id(1L)
                .name("ENG")
                .description("Engineering")
                .build();

        UserDTO.Response response = UserDTO.Response.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .corporatePhoneNumber("92988000001")
                .defaultLanguage("pt-BR")
                .status(UserStatus.ACTIVE)
                .lastLoginAt(now)
                .roles(List.of(role))
                .userRoles(List.of("ROLE_ADMIN"))
                .departments(List.of(dept))
                .build();

        assertThat(response.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(response.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(response.getLastLoginAt()).isEqualTo(now);
        assertThat(response.getRoles()).hasSize(1);
        assertThat(response.getRoles().get(0).getPermissions()).hasSize(1);
        assertThat(response.getRoles().get(0).getPermissions().get(0).getPermissionId()).isEqualTo("SYS_CTRL");
        assertThat(response.getUserRoles()).containsExactly("ROLE_ADMIN");
        assertThat(response.getDepartments()).hasSize(1);
    }

    @Test
    @DisplayName("Resume builds with basic fields")
    void shouldBuildResume() {
        UserDTO.Resume resume = UserDTO.Resume.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .build();

        assertThat(resume.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(resume.getFullName()).isEqualTo("John Doe");
    }

    @Test
    @DisplayName("Base fields are inherited by Request and Update")
    void shouldInheritBaseFieldsInSubclasses() {
        UserDTO.Request request = UserDTO.Request.builder()
                .fullName("John")
                .build();
        assertThat(request.getFullName()).isEqualTo("John");

        UserDTO.Update update = UserDTO.Update.builder()
                .fullName("Jane")
                .build();
        assertThat(update.getFullName()).isEqualTo("Jane");
    }

    @Test
    @DisplayName("RolePermissionDTO builds with permissionId and description")
    void shouldBuildRolePermissionDTO() {
        RoleDTO.RolePermissionDTO perm = RoleDTO.RolePermissionDTO.builder()
                .permissionId("SEPARATION_START_STOP")
                .description("Iniciar/Finalizar Separação")
                .build();

        assertThat(perm.getPermissionId()).isEqualTo("SEPARATION_START_STOP");
        assertThat(perm.getDescription()).isEqualTo("Iniciar/Finalizar Separação");
    }
}
