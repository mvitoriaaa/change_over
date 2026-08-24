package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.ChangeOverModuleDTO;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.utils.DepartmentMapperHelper;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;
import java.util.List;

@Mapper(
    componentModel = "spring"
)
public abstract class UserMapper {

    // Employee.registrationNumber → User.registrationNumber (shared PK)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "employee", ignore = true)
    @Mapping(target = "userSettings", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "registrationNumber", source = "registrationNumber")
    public abstract User toUser(UserDTO.Request request);

    @Mapping(target = "user", ignore = true)
    @Mapping(target = "jobAssignments", ignore = true)
    public abstract Employee toEmployee(UserDTO.Request request);

    // Navigates user.employee.fullName, user.employee.corporateEmail, etc.
    @Mapping(target = "fullName", source = "employee.fullName")
    @Mapping(target = "corporateEmail", source = "employee.corporateEmail")
    @Mapping(target = "corporatePhoneNumber", source = "employee.corporatePhoneNumber")
    @Mapping(target = "userRoles", source = "userRoles")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "lastLoginAt", source = "lastLoginAt")
    @Mapping(target = "defaultLanguage", source = "user.userSettings.defaultLanguage")
    @Mapping(target = "departments", source = "user", qualifiedByName = "getDepartments")
    @Mapping(target = "hasPassword", expression = "java(user.getPasswordHash() != null && !user.getPasswordHash().isBlank())")
    public abstract UserDTO.Response toResponseDTO(User user);

    @Mapping(target = "fullName", source = "employee.fullName")
    @Mapping(target = "corporateEmail", source = "employee.corporateEmail")
    @Mapping(target = "corporatePhoneNumber", source = "employee.corporatePhoneNumber")
    @Mapping(target = "departments", source = "user", qualifiedByName = "getDepartments")
    public abstract UserDTO.Resume toResumeDTO(User user);

    @Mapping(target = "fullName", source = "fullName")
    @Mapping(target = "corporateEmail", source = "corporateEmail")
    @Mapping(target = "corporatePhoneNumber", source = "corporatePhoneNumber")
    @Mapping(target = "registrationNumber", source = "registrationNumber")
    @Mapping(target = "departments", source = "employee", qualifiedByName = "getDepartmentsFromEmployee")
    public abstract UserDTO.Resume toResumeDTO(Employee employee);

    @Mapping(target = "permissionId", source = "permission.permissionId")
    @Mapping(target = "description", source = "permission.description")
    public abstract RoleDTO.RolePermissionDTO toRolePermissionDTO(RolePermission rolePermission);

    @Mapping(target = "roleId", source = "role.roleId")
    @Mapping(target = "displayName", source = "role.displayName")
    @Mapping(target = "internalValue", source = "role.internalValue")
    @Mapping(target = "permissions", source = "role.permissions")
    @Mapping(target = "module", source = "module")
    public abstract RoleDTO toUserRoleDTO(UserRole userRole);

    @Mapping(target = "module", ignore = true)
    public abstract RoleDTO toRoleDTO(Role role);

    public abstract RoleDTO.RoleResumeDTO toRoleResumeDTO(Role role);

    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "roleBlacklist", source = "module", qualifiedByName = "getRoleBlacklist" )
    public abstract ChangeOverModuleDTO toModuleDTO(ChangeOverModule module);

    @Autowired
    private DepartmentMapperHelper departmentMapperHelper;

    @Named("getRoleBlacklist")
    public List<String> mapRoleBlacklist(ChangeOverModule module) {
        if (module.getRoleBlacklist() == null || module.getRoleBlacklist().isBlank()) return List.of();
        return Arrays.stream(module.getRoleBlacklist().split(",")).toList();
    }

    @Named("getDepartments")
    public List<DepartmentDTO> mapDepartments(User user) {
        Employee employee = user.getEmployee();
        return departmentMapperHelper.mapActiveDepartments(employee);
    }

    @Named("getDepartmentsFromEmployee")
    public List<DepartmentDTO> mapDepartmentsFromEmployee(Employee employee) {
        return departmentMapperHelper.mapActiveDepartments(employee);
    }

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "employee", ignore = true)
    @Mapping(target = "userSettings", ignore = true)
    @Mapping(target = "registrationNumber", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "status", ignore = true)
    public abstract void updateUserFromDto(UserDTO.Update dto, @MappingTarget User user);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "jobAssignments", ignore = true)
    @Mapping(target = "registrationNumber", ignore = true)
    public abstract void updateEmployeeFromDto(UserDTO.Update dto, @MappingTarget Employee employee);
}
