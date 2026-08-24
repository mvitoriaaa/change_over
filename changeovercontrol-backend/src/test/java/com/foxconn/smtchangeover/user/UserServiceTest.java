package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import com.foxconn.smtchangeover.service.PasswordService;
import com.foxconn.smtchangeover.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService tests")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private UserRoleAssignmentRepository userRoleAssignmentRepository;
    @Mock private ChangeOverModuleRepository moduleRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private JobAssignmentRepository jobAssignmentRepository;
    @Mock private UserSettingsRepository userSettingsRepository;
    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private PasswordService passwordService;

    @InjectMocks
    private UserService userService;

    private UserDTO.Request createRequest;
    private UserDTO.Response mockResponse;
    private User mockUser;
    private Employee mockEmployee;
    private UserSettings mockSettings;

    @BeforeEach
    void setUp() {
        createRequest = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .defaultLanguage("pt-BR")
                .build();

        mockEmployee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .build();

        mockUser = User.builder()
                .registrationNumber("emp001")
                .status(UserStatus.ACTIVE)
                .build();

        mockSettings = UserSettings.builder()
                .registrationNumber("emp001")
                .defaultLanguage("pt-BR")
                .build();

        mockResponse = UserDTO.Response.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .status(UserStatus.ACTIVE)
                .build();
    }

    // ---- create ----

    @Test
    @DisplayName("create happy path without departments or roles")
    void shouldCreateUserSuccessfully() {
        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(false);
        when(userMapper.toEmployee(createRequest)).thenReturn(mockEmployee);
        when(employeeRepository.save(mockEmployee)).thenReturn(mockEmployee);
        when(userMapper.toUser(createRequest)).thenReturn(mockUser);
        when(userRepository.save(any(User.class))).thenReturn(mockUser);
        when(userSettingsRepository.save(any(UserSettings.class))).thenReturn(mockSettings);
        when(userMapper.toResponseDTO(any(User.class))).thenReturn(mockResponse);

        UserDTO.Response result = userService.create(createRequest);

        assertThat(result).isEqualTo(mockResponse);
        verify(userRepository).existsByRegistrationNumber("emp001");
        verify(employeeRepository).save(mockEmployee);
        verify(userRepository).save(any(User.class));
        verify(userSettingsRepository).save(any(UserSettings.class));
        verify(jobAssignmentRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("create uses default language pt-BR when not provided")
    void shouldUseDefaultLanguageWhenNotProvided() {
        UserDTO.Request requestWithoutLanguage = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .defaultLanguage(null)
                .build();

        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(false);
        when(userMapper.toEmployee(requestWithoutLanguage)).thenReturn(mockEmployee);
        when(employeeRepository.save(mockEmployee)).thenReturn(mockEmployee);
        when(userMapper.toUser(requestWithoutLanguage)).thenReturn(mockUser);
        when(userRepository.save(any(User.class))).thenReturn(mockUser);
        when(userSettingsRepository.save(any(UserSettings.class))).thenAnswer(inv -> {
            UserSettings s = inv.getArgument(0);
            assertThat(s.getDefaultLanguage()).isEqualTo("pt-BR");
            return mockSettings;
        });
        when(userMapper.toResponseDTO(any(User.class))).thenReturn(mockResponse);

        userService.create(requestWithoutLanguage);

        verify(userSettingsRepository).save(argThat(s -> "pt-BR".equals(s.getDefaultLanguage())));
    }

    @Test
    @DisplayName("create with departmentIdList saves job assignments")
    void shouldCreateJobAssignmentsWhenDepartmentsProvided() {
        createRequest = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .departmentIdList(List.of(1L, 2L))
                .build();

        Department dept1 = Department.builder().id(1L).name("ENG").build();
        Department dept2 = Department.builder().id(2L).name("MFG").build();
        List<JobAssignment> savedAssignments = List.of(
                JobAssignment.builder().assignmentId(1).build(),
                JobAssignment.builder().assignmentId(2).build()
        );

        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(false);
        when(userMapper.toEmployee(createRequest)).thenReturn(mockEmployee);
        when(employeeRepository.save(mockEmployee)).thenReturn(mockEmployee);
        when(departmentRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(dept1, dept2));
        when(jobAssignmentRepository.saveAll(anyList())).thenReturn(savedAssignments);
        when(userMapper.toUser(createRequest)).thenReturn(mockUser);
        when(userRepository.save(any(User.class))).thenReturn(mockUser);
        when(userSettingsRepository.save(any(UserSettings.class))).thenReturn(mockSettings);
        when(userMapper.toResponseDTO(any(User.class))).thenReturn(mockResponse);

        UserDTO.Response result = userService.create(createRequest);

        assertThat(result).isEqualTo(mockResponse);
        verify(jobAssignmentRepository).saveAll(argThat(list -> ((List<?>) list).size() == 2));
    }

    @Test
    @DisplayName("create with rolesIds sets roles on user")
    void shouldSetRolesWhenRolesIdsProvided() {
        createRequest = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .roles(List.of(new UserDTO.UserRoleRequest(1, 1L)))
                .build();

        Role role = Role.builder().roleId(1).internalValue("ROLE_ADMIN").build();
        ChangeOverModule module = ChangeOverModule.builder().id(1L).internalValue("MODULE_TEST").roleBlacklist("").build();
        UserRole userRole = UserRole.builder().role(role).module(module).build();

        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(false);
        when(userMapper.toEmployee(createRequest)).thenReturn(mockEmployee);
        when(employeeRepository.save(mockEmployee)).thenReturn(mockEmployee);
        when(userMapper.toUser(createRequest)).thenReturn(mockUser);
        when(userRoleRepository.findById(1)).thenReturn(Optional.of(role));
        when(moduleRepository.findById(1L)).thenReturn(Optional.of(module));
        when(userRoleAssignmentRepository.saveAll(anyList())).thenReturn(List.of(userRole));
        when(userRepository.save(any(User.class))).thenReturn(mockUser);
        when(userSettingsRepository.save(any(UserSettings.class))).thenReturn(mockSettings);
        when(userMapper.toResponseDTO(any(User.class))).thenReturn(mockResponse);

        userService.create(createRequest);

        verify(userRoleRepository).findById(1);
        verify(moduleRepository).findById(1L);
        verify(userRoleAssignmentRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("create throws when registrationNumber already exists")
    void shouldThrowWhenRegistrationNumberAlreadyExists() {
        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> userService.create(createRequest));

        verify(employeeRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("create throws when some departments not found")
    void shouldThrowWhenDepartmentsNotFound() {
        createRequest = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .departmentIdList(List.of(1L, 99L))
                .build();

        when(userRepository.existsByRegistrationNumber("emp001")).thenReturn(false);
        when(userMapper.toEmployee(createRequest)).thenReturn(mockEmployee);
        when(employeeRepository.save(mockEmployee)).thenReturn(mockEmployee);
        when(departmentRepository.findAllById(List.of(1L, 99L)))
                .thenReturn(List.of(Department.builder().id(1L).build())); // only 1 found

        assertThrows(IllegalArgumentException.class, () -> userService.create(createRequest));

        verify(jobAssignmentRepository, never()).saveAll(anyList());
        verify(userRepository, never()).save(any());
    }

    // ---- findByRegistrationNumber ----

    @Test
    @DisplayName("findByRegistrationNumber returns mapped response")
    void shouldFindUserByRegistrationNumber() {
        when(userRepository.findById("emp001")).thenReturn(Optional.of(mockUser));
        when(userMapper.toResponseDTO(mockUser)).thenReturn(mockResponse);

        UserDTO.Response result = userService.findByRegistrationNumber("emp001");

        assertThat(result).isEqualTo(mockResponse);
    }

    @Test
    @DisplayName("findByRegistrationNumber throws when user not found")
    void shouldThrowWhenUserNotFound() {
        when(userRepository.findById("emp001")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> userService.findByRegistrationNumber("emp001"));
    }

    // ---- findAll ----

    @Test
    @DisplayName("findAll with null keyword returns empty page")
    void shouldReturnEmptyPageWhenKeywordNull() {
        Pageable pageable = PageRequest.of(0, 10);
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();

        Page<UserDTO.Response> result = userService.findAll(null, pageable, filters);

        assertThat(result).isEmpty();
        verify(userRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("findAll with empty keyword returns empty page")
    void shouldReturnEmptyPageWhenKeywordEmpty() {
        Pageable pageable = PageRequest.of(0, 10);
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();

        Page<UserDTO.Response> result = userService.findAll("", pageable, filters);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findAll with keyword queries repository")
    void shouldQueryRepositoryWhenKeywordProvided() {
        Pageable pageable = PageRequest.of(0, 10);
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();
        Page<User> userPage = new PageImpl<>(List.of(mockUser));

        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
        when(userMapper.toResponseDTO(mockUser)).thenReturn(mockResponse);

        Page<UserDTO.Response> result = userService.findAll("john", pageable, filters);

        assertThat(result.getContent()).hasSize(1);
        verify(userRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("findAll applies default sort when unsorted")
    void shouldApplyDefaultSortWhenUnsorted() {
        Pageable unsortedPageable = PageRequest.of(0, 10);
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();
        Page<User> emptyPage = new PageImpl<>(List.of());

        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        userService.findAll("keyword", unsortedPageable, filters);

        verify(userRepository).findAll(any(Specification.class), argThat((Pageable p) ->
                p.getSort().getOrderFor("employee.fullName") != null
        ));
    }

    // ---- update ----

    @Test
    @DisplayName("update updates employee fields")
    void shouldUpdateEmployeeFieldsOnUpdate() {
        Employee employee = Employee.builder().registrationNumber("emp001").fullName("Old Name").build();
        User user = User.builder().registrationNumber("emp001").employee(employee).build();

        UserDTO.Update updateRequest = UserDTO.Update.builder()
                .fullName("New Name")
                .build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        UserDTO.Response result = userService.update("emp001", updateRequest);

        assertThat(result).isEqualTo(mockResponse);
        verify(userMapper).updateEmployeeFromDto(updateRequest, employee);
        verify(employeeRepository).save(employee);
    }

    @Test
    @DisplayName("update with rolesIds updates user roles")
    void shouldUpdateRolesOnUpdate() {
        User user = User.builder().registrationNumber("emp001").employee(mockEmployee).build();
        Role newRole = Role.builder().roleId(2).internalValue("ROLE_TECHNICIAN").build();
        ChangeOverModule module = ChangeOverModule.builder().id(1L).internalValue("MODULE_TEST").roleBlacklist("").build();
        UserRole userRole = UserRole.builder().role(newRole).module(module).build();

        UserDTO.Update updateRequest = UserDTO.Update.builder()
                .roles(List.of(new UserDTO.UserRoleRequest(2, 1L)))
                .build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(employeeRepository.save(any())).thenReturn(mockEmployee);
        when(userRoleRepository.findById(2)).thenReturn(Optional.of(newRole));
        when(moduleRepository.findById(1L)).thenReturn(Optional.of(module));
        when(userRoleAssignmentRepository.saveAll(anyList())).thenReturn(List.of(userRole));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        userService.update("emp001", updateRequest);

        verify(userRoleAssignmentRepository).deleteByUser(user);
        verify(userRoleRepository).findById(2);
        verify(moduleRepository).findById(1L);
        assertThat(user.getRoles()).hasSize(1);
    }

    @Test
    @DisplayName("update with defaultLanguage updates userSettings")
    void shouldUpdateDefaultLanguageOnUpdate() {
        User user = User.builder().registrationNumber("emp001").employee(mockEmployee).build();
        UserSettings settings = UserSettings.builder()
                .registrationNumber("emp001")
                .defaultLanguage("pt-BR")
                .build();

        UserDTO.Update updateRequest = UserDTO.Update.builder()
                .defaultLanguage("en-US")
                .build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(employeeRepository.save(any())).thenReturn(mockEmployee);
        when(userSettingsRepository.findById("emp001")).thenReturn(Optional.of(settings));
        when(userSettingsRepository.save(settings)).thenReturn(settings);
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        userService.update("emp001", updateRequest);

        assertThat(settings.getDefaultLanguage()).isEqualTo("en-US");
        verify(userSettingsRepository).save(settings);
    }

    @Test
    @DisplayName("update with departmentIdList closes removed and adds new assignments")
    void shouldSyncDepartmentsOnUpdate() {
        Employee employee = Employee.builder().registrationNumber("emp001").build();
        User user = User.builder().registrationNumber("emp001").employee(employee).build();

        Department deptToKeep = Department.builder().id(1L).name("ENG").build();
        Department deptToAdd = Department.builder().id(3L).name("QA").build();

        JobAssignment activeToKeep = JobAssignment.builder()
                .assignmentId(1).department(deptToKeep).endDate(null).build();
        JobAssignment activeToClose = JobAssignment.builder()
                .assignmentId(2).department(Department.builder().id(2L).name("MFG").build()).endDate(null).build();

        UserDTO.Update updateRequest = UserDTO.Update.builder()
                .departmentIdList(List.of(1L, 3L))
                .build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(employeeRepository.save(any())).thenReturn(employee);
        when(jobAssignmentRepository.findByEmployeeRegistrationNumber("emp001"))
                .thenReturn(List.of(activeToKeep, activeToClose));
        when(jobAssignmentRepository.saveAll(anyList())).thenReturn(List.of());
        when(departmentRepository.findAllById(anyList())).thenReturn(List.of(deptToAdd));
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        userService.update("emp001", updateRequest);

        // activeToClose should have endDate set
        assertThat(activeToClose.getEndDate()).isNotNull();
        verify(jobAssignmentRepository, atLeastOnce()).saveAll(anyList());
    }

    @Test
    @DisplayName("update throws when user not found")
    void shouldThrowOnUpdateWhenUserNotFound() {
        when(userRepository.findById("emp001")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.update("emp001", UserDTO.Update.builder().build()));
    }

    @Test
    @DisplayName("update skips employee update when employee is null")
    void shouldSkipEmployeeUpdateWhenEmployeeNull() {
        User user = User.builder().registrationNumber("emp001").employee(null).build();
        UserDTO.Update updateRequest = UserDTO.Update.builder().fullName("New Name").build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        userService.update("emp001", updateRequest);

        verify(userMapper, never()).updateEmployeeFromDto(any(), any());
        verify(employeeRepository, never()).save(any());
    }

    // ---- updateStatus ----

    @Test
    @DisplayName("updateStatus updates user status")
    void shouldUpdateUserStatus() {
        User user = User.builder().registrationNumber("emp001").status(UserStatus.ACTIVE).build();
        UserDTO.UpdateStatus statusRequest = UserDTO.UpdateStatus.builder()
                .status(UserStatus.INACTIVE)
                .build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponseDTO(user)).thenReturn(mockResponse);

        UserDTO.Response result = userService.updateStatus("emp001", statusRequest);

        assertThat(result).isEqualTo(mockResponse);
        assertThat(user.getStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    @DisplayName("updateStatus throws when user not found")
    void shouldThrowOnUpdateStatusWhenUserNotFound() {
        when(userRepository.findById("emp001")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.updateStatus("emp001",
                        UserDTO.UpdateStatus.builder().status(UserStatus.INACTIVE).build()));
    }

    // ---- changePassword ----

    @Test
    @DisplayName("changePassword encodes and saves new password")
    void shouldChangePasswordSuccessfully() {
        User user = User.builder().registrationNumber("emp001").passwordHash("old").build();

        when(userRepository.findById("emp001")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPass123")).thenReturn("encoded_newPass123");
        when(userRepository.save(user)).thenReturn(user);

        userService.changePassword("emp001", "newPass123");

        assertThat(user.getPasswordHash()).isEqualTo("encoded_newPass123");
        verify(passwordEncoder).encode("newPass123");
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("changePassword throws when user not found")
    void shouldThrowOnChangePasswordWhenUserNotFound() {
        when(userRepository.findById("emp001")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> userService.changePassword("emp001", "anyPassword"));

        verify(passwordEncoder, never()).encode(any());
    }
}
