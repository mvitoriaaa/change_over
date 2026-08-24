package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRoleAssignmentRepository userRoleAssignmentRepository;
    private final ChangeOverModuleRepository moduleRepository;
    private final DepartmentRepository departmentRepository;
    private final JobAssignmentRepository jobAssignmentRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final UserNotificationModuleRepository userNotificationModuleRepository;
    private final NotificationModulesRepository notificationModulesRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final PasswordService passwordService;

    @Transactional
    public UserDTO.Response create(UserDTO.Request request) {
        if (userRepository.existsByRegistrationNumber(request.getRegistrationNumber())) {
            throw new IllegalArgumentException("Registration number already exists: " + request.getRegistrationNumber());
        }

        Employee employee = userMapper.toEmployee(request);
        employee = employeeRepository.save(employee);

        List<JobAssignment> savedAssignments = List.of();
        if (request.getDepartmentIdList() != null && !request.getDepartmentIdList().isEmpty()) {
            List<Department> departments = fetchDepartments(request.getDepartmentIdList());
            savedAssignments = buildAndSaveAssignments(employee, departments);
        }

        User user = userMapper.toUser(request);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        List<UserRole> savedUserRoles = List.of();
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            savedUserRoles = buildAndSaveUserRoles(user, request.getRoles());
        }

        String language = (request.getDefaultLanguage() != null) ? request.getDefaultLanguage() : "pt-BR";
        UserSettings settings = userSettingsRepository.save(UserSettings.builder()
                .user(user)
                .defaultLanguage(language)
                .build());

        employee.setJobAssignments(savedAssignments);
        user.setEmployee(employee);
        user.setRoles(savedUserRoles);
        user.loadTranscient();
        user.setUserSettings(settings);

        if (request.getNotificationModuleIds() != null) {
            syncNotificationModules(user, request.getNotificationModuleIds());
        }

        passwordService.sendRegistrationEmailAsync(user.getRegistrationNumber());

        return userMapper.toResponseDTO(user);
    }

    public UserDTO.Response findByRegistrationNumber(String registrationNumber) {
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));
        return userMapper.toResponseDTO(user);
    }

    public UserDTO.Response findSelfUser() {
        User loggedUser = User.getLoggedUser();
        User user = userRepository.findById(loggedUser.getRegistrationNumber())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + loggedUser.getRegistrationNumber()));
        return userMapper.toResponseDTO(user);
    }

    public Page<UserDTO.Response> findAll(String keyword, Pageable pageable, MultiValueMap<String, String> filters) {
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        boolean hasRoleFilter = filters != null && filters.containsKey("roleid") && !filters.getOrDefault("roleid", List.of()).stream().allMatch(String::isEmpty);
        boolean hasDeptFilter = filters != null && filters.containsKey("departmentid") && !filters.getOrDefault("departmentid", List.of()).stream().allMatch(String::isEmpty);
        if (!hasKeyword && !hasRoleFilter && !hasDeptFilter) return Page.empty(pageable);

        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by("employee.fullName").ascending());
        }
        return userRepository.findAll(UserSpecification.withFilters(keyword, filters), pageable)
                .map(userMapper::toResponseDTO);
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LanguageDTO {
        private String lang;
    }

    @Transactional
    public void updateSelfLang(LanguageDTO languageDTO) {
        User user = User.getLoggedUser();
        userSettingsRepository.findById(user.getUsername()).ifPresent(settings -> {
            settings.setDefaultLanguage(languageDTO.getLang());
            userSettingsRepository.save(settings);
        });
    }

    @Transactional
    public UserDTO.Response update(String registrationNumber, UserDTO.Update request) {
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));

        Employee employee = user.getEmployee();
        if (employee != null) {
            userMapper.updateEmployeeFromDto(request, employee);
            employeeRepository.save(employee);
        }

        if (request.getRoles() != null) {
            userRoleAssignmentRepository.deleteByUser(user);
            List<UserRole> userRoles = List.of();
            if (!request.getRoles().isEmpty()) {
                userRoles = buildAndSaveUserRoles(user, request.getRoles());
            }
            user.setRoles(userRoles);
            userRepository.save(user);
        }

        if (request.getDefaultLanguage() != null) {
            userSettingsRepository.findById(registrationNumber).ifPresent(settings -> {
                settings.setDefaultLanguage(request.getDefaultLanguage());
                userSettingsRepository.save(settings);
            });
        }

        if (request.getDepartmentIdList() != null && employee != null) {
            syncDepartments(employee, request.getDepartmentIdList());
        }

        if (request.getNotificationModuleIds() != null) {
            syncNotificationModules(user, request.getNotificationModuleIds());
        }

        userRepository.flush();
        user.loadTranscient();

        return userMapper.toResponseDTO(user);
    }

    public UserDTO.Response updateStatus(String registrationNumber, UserDTO.UpdateStatus request) {
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));
        user.setStatus(request.getStatus());
        user = userRepository.save(user);
        return userMapper.toResponseDTO(user);
    }

    public List<DepartmentDTO> getDepartmentsWithUsers() {
        return departmentRepository.findAllWithActiveAssignments(LocalDate.now())
                .stream()
                .map(dep -> DepartmentDTO.builder()
                        .id(dep.getId())
                        .name(dep.getName())
                        .description(dep.getDescription())
                        .build())
                .collect(Collectors.toList());
    }

    public void changePassword(String registrationNumber, String newPassword) {
        User user = userRepository.findById(registrationNumber)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + registrationNumber));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private List<UserRole> buildAndSaveUserRoles(User user, List<UserDTO.UserRoleRequest> roleRequests) {
        List<UserRole> userRoles = new ArrayList<>(roleRequests.size());
        for (UserDTO.UserRoleRequest req : roleRequests) {
            Role role = userRoleRepository.findById(req.getRoleId())
                    .orElseThrow(() -> new EntityNotFoundException("Role not found: " + req.getRoleId()));
            ChangeOverModule module = moduleRepository.findById(req.getModuleId())
                    .orElseThrow(() -> new EntityNotFoundException("Module not found: " + req.getModuleId()));
            userRoles.add(UserRole.builder().user(user).role(role).module(module).build());
        }
        return userRoleAssignmentRepository.saveAll(userRoles);
    }

    private List<Department> fetchDepartments(List<Long> ids) {
        List<Department> departments = departmentRepository.findAllById(ids);
        if (departments.size() != ids.size()) {
            throw new IllegalArgumentException("One or more departments not found: " + ids);
        }
        return departments;
    }

    private List<JobAssignment> buildAndSaveAssignments(Employee employee, List<Department> departments) {
        List<JobAssignment> assignments = new ArrayList<>(departments.size());
        for (Department dept : departments) {
            assignments.add(JobAssignment.builder()
                    .employee(employee)
                    .department(dept)
                    .startDate(LocalDate.now())
                    .build());
        }
        return jobAssignmentRepository.saveAll(assignments);
    }

    /**
     * Syncs active job assignments to exactly the requested department IDs.
     * Closes removed departments (endDate = today), adds new ones. O(n).
     */
    private void syncDepartments(Employee employee, List<Long> requestedIds) {
        Set<Long> requestedSet = new HashSet<>(requestedIds);

        // Build Map<departmentId, JobAssignment> for currently active assignments
        List<JobAssignment> allAssignments =
                jobAssignmentRepository.findByEmployeeRegistrationNumber(employee.getRegistrationNumber());

        Map<Long, JobAssignment> activeByDeptId = new HashMap<>();
        for (JobAssignment ja : allAssignments) {
            if (ja.getEndDate() == null) {
                activeByDeptId.put(ja.getDepartment().getId(), ja);
            }
        }

        // Close assignments for departments no longer requested
        List<JobAssignment> toClose = new ArrayList<>();
        for (Map.Entry<Long, JobAssignment> entry : activeByDeptId.entrySet()) {
            if (!requestedSet.contains(entry.getKey())) {
                entry.getValue().setEndDate(LocalDate.now());
                toClose.add(entry.getValue());
            }
        }
        if (!toClose.isEmpty()) {
            jobAssignmentRepository.saveAll(toClose);
        }

        // Add assignments for new departments not yet active
        Set<Long> toAddIds = new HashSet<>(requestedSet);
        toAddIds.removeAll(activeByDeptId.keySet());
        if (!toAddIds.isEmpty()) {
            List<Department> newDepts = fetchDepartments(new ArrayList<>(toAddIds));
            buildAndSaveAssignments(employee, newDepts);
        }
    }

    public List<Long> getUserNotificationModuleIds(String registrationNumber) {
        if (!userRepository.existsByRegistrationNumber(registrationNumber)) {
            throw new EntityNotFoundException("User not found: " + registrationNumber);
        }
        return userNotificationModuleRepository.findModuleIdsByUserRegistrationNumber(registrationNumber);
    }

    private void syncNotificationModules(User user, List<Long> moduleIds) {
        userNotificationModuleRepository.deleteByUserRegistrationNumber(user.getRegistrationNumber());
        if (moduleIds.isEmpty()) return;
        for (Long moduleId : moduleIds) {
            notificationModulesRepository.findByModule_Id(moduleId).ifPresent(notifModule ->
                    userNotificationModuleRepository.save(
                            com.foxconn.smtchangeover.model.UserNotificationModule.builder()
                                    .user(user)
                                    .notificationModule(notifModule)
                                    .build()));
        }
    }
}
