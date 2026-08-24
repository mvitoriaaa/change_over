package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.utils.DepartmentMapperHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserMapper tests")
class UserMapperTest {

    private UserMapper mapper;
    
    private final DepartmentMapperHelper departmentMapperHelper = new DepartmentMapperHelper();

    @BeforeEach
    void setUp() throws Exception {
        mapper = Mappers.getMapper(UserMapper.class);

        // Use reflection to inject the real DepartmentMapperHelper into the parent class
        Field field = UserMapper.class.getDeclaredField("departmentMapperHelper");
        field.setAccessible(true);
        field.set(mapper, departmentMapperHelper);
    }

    // ---- toUser ----

    @Test
    @DisplayName("toUser maps registrationNumber from request")
    void shouldMapRequestToUser() {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .defaultLanguage("pt-BR")
                .build();

        User user = mapper.toUser(request);

        assertThat(user).isNotNull();
        assertThat(user.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(user.getPasswordHash()).isNull();
        assertThat(user.getRoles()).isNull();
        assertThat(user.getEmployee()).isNull();
        assertThat(user.getUserSettings()).isNull();
    }

    @Test
    @DisplayName("toUser with null returns null")
    void shouldReturnNullForNullRequest() {
        assertThat(mapper.toUser((UserDTO.Request) null)).isNull();
    }

    // ---- toEmployee ----

    @Test
    @DisplayName("toEmployee maps employee fields from request")
    void shouldMapRequestToEmployee() {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .corporatePhoneNumber("92988000001")
                .build();

        Employee employee = mapper.toEmployee(request);

        assertThat(employee).isNotNull();
        assertThat(employee.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(employee.getFullName()).isEqualTo("John Doe");
        assertThat(employee.getCorporateEmail()).isEqualTo("john@foxconn.com");
        assertThat(employee.getCorporatePhoneNumber()).isEqualTo("92988000001");
        assertThat(employee.getUser()).isNull();
        assertThat(employee.getJobAssignments()).isNull();
    }

    @Test
    @DisplayName("toEmployee with null returns null")
    void shouldReturnNullForNullRequestToEmployee() {
        assertThat(mapper.toEmployee((UserDTO.Request) null)).isNull();
    }

    // ---- toResponseDTO ----

    @Test
    @DisplayName("toResponseDTO maps all fields from user with employee and settings")
    void shouldMapUserToResponseDTOWithAllFields() {
        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .corporatePhoneNumber("92988000001")
                .jobAssignments(List.of())
                .build();

        UserSettings settings = UserSettings.builder()
                .defaultLanguage("pt-BR")
                .build();

        Role role = Role.builder()
                .roleId(1)
                .displayName("Admin")
                .internalValue("ROLE_ADMIN")
                .permissions(List.of())
                .build();
        ChangeOverModule module = ChangeOverModule.builder()
                .id(1L)
                .internalValue("MODULE_TEST")
                .roleBlacklist("")
                .build();
        UserRole userRole = UserRole.builder()
                .role(role)
                .module(module)
                .build();

        User user = User.builder()
                .registrationNumber("emp001")
                .status(UserStatus.ACTIVE)
                .roles(List.of(userRole))
                .employee(employee)
                .userSettings(settings)
                .build();
        user.loadTranscient();

        UserDTO.Response response = mapper.toResponseDTO(user);

        assertThat(response).isNotNull();
        assertThat(response.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(response.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(response.getFullName()).isEqualTo("John Doe");
        assertThat(response.getCorporateEmail()).isEqualTo("john@foxconn.com");
        assertThat(response.getCorporatePhoneNumber()).isEqualTo("92988000001");
        assertThat(response.getDefaultLanguage()).isEqualTo("pt-BR");
        assertThat(response.getUserRoles()).contains("ROLE_ADMIN_MODULE_TEST");
        assertThat(response.getRoles()).hasSize(1);
        assertThat(response.getDepartments()).isNotNull();
    }

    @Test
    @DisplayName("toResponseDTO with null employee maps null employee fields")
    void shouldHandleNullEmployee() {
        User user = User.builder()
                .registrationNumber("emp001")
                .status(UserStatus.ACTIVE)
                .employee(null)
                .build();
        user.loadTranscient();

        UserDTO.Response response = mapper.toResponseDTO(user);

        assertThat(response).isNotNull();
        assertThat(response.getFullName()).isNull();
        assertThat(response.getCorporateEmail()).isNull();
        assertThat(response.getDepartments()).isEmpty();
    }

    @Test
    @DisplayName("toResponseDTO with null userSettings maps null defaultLanguage")
    void shouldHandleNullUserSettings() {
        User user = User.builder()
                .registrationNumber("emp001")
                .userSettings(null)
                .build();
        user.loadTranscient();

        UserDTO.Response response = mapper.toResponseDTO(user);

        assertThat(response.getDefaultLanguage()).isNull();
    }

    @Test
    @DisplayName("toResponseDTO maps active departments only")
    void shouldMapOnlyActiveDepartments() {
        Department activeDept = Department.builder().id(1L).name("ENG").description("Eng").build();
        Department inactiveDept = Department.builder().id(2L).name("QA").description("QA").build();

        JobAssignment activeAssignment = JobAssignment.builder()
                .assignmentId(1)
                .department(activeDept)
                .startDate(LocalDate.now().minusDays(10))
                .endDate(null)
                .build();

        JobAssignment inactiveAssignment = JobAssignment.builder()
                .assignmentId(2)
                .department(inactiveDept)
                .startDate(LocalDate.now().minusDays(30))
                .endDate(LocalDate.now().minusDays(5))
                .build();

        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .jobAssignments(List.of(activeAssignment, inactiveAssignment))
                .build();

        User user = User.builder()
                .registrationNumber("emp001")
                .employee(employee)
                .build();
        user.loadTranscient();

        UserDTO.Response response = mapper.toResponseDTO(user);

        assertThat(response.getDepartments()).hasSize(1);
        assertThat(response.getDepartments().get(0).getName()).isEqualTo("ENG");
    }

    @Test
    @DisplayName("toResponseDTO with null returns null")
    void shouldReturnNullForNullUser() {
        assertThat(mapper.toResponseDTO(null)).isNull();
    }

    // ---- toResumeDTO ----

    @Test
    @DisplayName("toResumeDTO maps basic fields from employee")
    void shouldMapUserToResumeDTO() {
        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .corporatePhoneNumber("92988000001")
                .build();

        User user = User.builder()
                .registrationNumber("emp001")
                .employee(employee)
                .build();

        UserDTO.Resume resume = mapper.toResumeDTO(user);

        assertThat(resume).isNotNull();
        assertThat(resume.getFullName()).isEqualTo("John Doe");
        assertThat(resume.getCorporateEmail()).isEqualTo("john@foxconn.com");
        assertThat(resume.getCorporatePhoneNumber()).isEqualTo("92988000001");
    }

    // ---- toUserRoleDTO ----

    @Test
    @DisplayName("toUserRoleDTO maps role with permissions")
    void shouldMapRoleToRoleDTOWithPermissions() {
        Permission perm = Permission.builder()
                .permissionId("SEPARATION_START_STOP")
                .description("Iniciar/Finalizar Separação")
                .build();

        RolePermission rolePermission = RolePermission.builder()
                .id(1)
                .permission(perm)
                .build();

        Role role = Role.builder()
                .roleId(1)
                .displayName("Operador")
                .internalValue("ROLE_OPERATOR")
                .permissions(List.of(rolePermission))
                .build();
        ChangeOverModule module = ChangeOverModule.builder()
                .id(1L)
                .name("Test Module")
                .internalValue("MODULE_TEST")
                .roleBlacklist("")
                .build();
        UserRole userRole = UserRole.builder()
                .role(role)
                .module(module)
                .build();

        RoleDTO dto = mapper.toUserRoleDTO(userRole);

        assertThat(dto).isNotNull();
        assertThat(dto.getRoleId()).isEqualTo(1);
        assertThat(dto.getDisplayName()).isEqualTo("Operador");
        assertThat(dto.getInternalValue()).isEqualTo("ROLE_OPERATOR");
        assertThat(dto.getPermissions()).hasSize(1);
        assertThat(dto.getPermissions().get(0).getPermissionId()).isEqualTo("SEPARATION_START_STOP");
        assertThat(dto.getPermissions().get(0).getDescription()).isEqualTo("Iniciar/Finalizar Separação");
        assertThat(dto.getModule()).isNotNull();
        assertThat(dto.getModule().getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("toUserRoleDTO with null permissions list returns null permissions")
    void shouldHandleNullPermissionsInRole() {
        Role role = Role.builder()
                .roleId(2)
                .displayName("Técnico")
                .internalValue("ROLE_TECHNICIAN")
                .permissions(null)
                .build();
        ChangeOverModule module = ChangeOverModule.builder()
                .id(1L)
                .internalValue("MODULE_TEST")
                .roleBlacklist("")
                .build();
        UserRole userRole = UserRole.builder()
                .role(role)
                .module(module)
                .build();

        RoleDTO dto = mapper.toUserRoleDTO(userRole);

        assertThat(dto).isNotNull();
        assertThat(dto.getPermissions()).isNull();
    }

    // ---- toRolePermissionDTO ----

    @Test
    @DisplayName("toRolePermissionDTO maps permissionId and description from nested Permission")
    void shouldMapRolePermissionDTO() {
        Permission perm = Permission.builder()
                .permissionId("CHECKLIST_MANAGE")
                .description("Cadastrar/Editar/Ativar e Desativar Checklist")
                .build();

        RolePermission rolePermission = RolePermission.builder()
                .id(10)
                .permission(perm)
                .build();

        RoleDTO.RolePermissionDTO dto = mapper.toRolePermissionDTO(rolePermission);

        assertThat(dto).isNotNull();
        assertThat(dto.getPermissionId()).isEqualTo("CHECKLIST_MANAGE");
        assertThat(dto.getDescription()).isEqualTo("Cadastrar/Editar/Ativar e Desativar Checklist");
    }

    @Test
    @DisplayName("toRolePermissionDTO with null returns null")
    void shouldReturnNullForNullRolePermission() {
        assertThat(mapper.toRolePermissionDTO(null)).isNull();
    }

    // ---- updateEmployeeFromDto ----

    @Test
    @DisplayName("updateEmployeeFromDto updates mutable fields and ignores nulls")
    void shouldUpdateEmployeeFromDtoIgnoringNulls() {
        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("Old Name")
                .corporateEmail("old@foxconn.com")
                .corporatePhoneNumber("11900000000")
                .build();

        UserDTO.Update update = UserDTO.Update.builder()
                .fullName("New Name")
                .corporateEmail(null)
                .build();

        mapper.updateEmployeeFromDto(update, employee);

        assertThat(employee.getRegistrationNumber()).isEqualTo("emp001");
        assertThat(employee.getFullName()).isEqualTo("New Name");
        assertThat(employee.getCorporateEmail()).isEqualTo("old@foxconn.com");
        assertThat(employee.getCorporatePhoneNumber()).isEqualTo("11900000000");
    }

    @Test
    @DisplayName("getDepartments returns empty list when employee has no jobAssignments")
    void shouldReturnEmptyDepartmentsWhenNoJobAssignments() {
        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .jobAssignments(null)
                .build();

        User user = User.builder()
                .registrationNumber("emp001")
                .employee(employee)
                .build();
        user.loadTranscient();

        List<DepartmentDTO> result = mapper.mapDepartments(user);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getDepartments deduplicates departments with same id")
    void shouldDeduplicateDepartments() {
        Department dept = Department.builder().id(1L).name("ENG").description("Eng").build();

        JobAssignment ja1 = JobAssignment.builder()
                .assignmentId(1).department(dept).endDate(null).build();
        JobAssignment ja2 = JobAssignment.builder()
                .assignmentId(2).department(dept).endDate(null).build();

        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .jobAssignments(List.of(ja1, ja2))
                .build();

        User user = User.builder()
                .registrationNumber("emp001")
                .employee(employee)
                .build();
        user.loadTranscient();

        List<DepartmentDTO> result = mapper.mapDepartments(user);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
    }
}
