package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.model.Permission;
import com.foxconn.smtchangeover.model.Role;
import com.foxconn.smtchangeover.model.RolePermission;
import com.foxconn.smtchangeover.repository.UserRoleRepository;
import com.foxconn.smtchangeover.service.RoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RoleService tests")
class RoleServiceTest {

    @Mock private UserRoleRepository userRoleRepository;
    @Mock private UserMapper userMapper;

    @InjectMocks
    private RoleService roleService;

    private Role operatorRole;
    private Role adminRole;
    private RoleDTO.RoleResumeDTO operatorDTO;
    private RoleDTO.RoleResumeDTO adminDTO;

    @BeforeEach
    void setUp() {
        Permission perm1 = Permission.builder()
                .permissionId("SEPARATION_START_STOP")
                .description("Iniciar/Finalizar Separação")
                .build();

        RolePermission rp1 = RolePermission.builder()
                .id(1)
                .permission(perm1)
                .build();

        operatorRole = Role.builder()
                .roleId(1)
                .displayName("Operador")
                .internalValue("ROLE_OPERATOR")
                .permissions(List.of(rp1))
                .build();

        adminRole = Role.builder()
                .roleId(5)
                .displayName("Admin")
                .internalValue("ROLE_ADMIN")
                .permissions(List.of())
                .build();

        operatorDTO = RoleDTO.RoleResumeDTO.builder()
                .roleId(1)
                .displayName("Operador")
                .internalValue("ROLE_OPERATOR")
                .permissions(List.of(RoleDTO.RolePermissionDTO.builder()
                        .permissionId("SEPARATION_START_STOP")
                        .description("Iniciar/Finalizar Separação")
                        .build()))
                .build();

        adminDTO = RoleDTO.RoleResumeDTO.builder()
                .roleId(5)
                .displayName("Admin")
                .internalValue("ROLE_ADMIN")
                .permissions(List.of())
                .build();
    }

    @Test
    @DisplayName("findAll returns all roles with permissions")
    void shouldReturnAllRolesWithPermissions() {
        when(userRoleRepository.findAllWithPermissions()).thenReturn(List.of(operatorRole, adminRole));
        when(userMapper.toRoleResumeDTO(operatorRole)).thenReturn(operatorDTO);
        when(userMapper.toRoleResumeDTO(adminRole)).thenReturn(adminDTO);

        List<RoleDTO.RoleResumeDTO> result = roleService.findAll();

        assertThat(result).hasSize(2);
        // Can't guarantee order, so check both roles are present
        assertThat(result).extracting(RoleDTO.RoleResumeDTO::getInternalValue)
                .containsExactlyInAnyOrder("ROLE_OPERATOR", "ROLE_ADMIN");
        
        // Find operator role and verify its permissions
        RoleDTO.RoleResumeDTO operatorResult = result.stream()
                .filter(r -> "ROLE_OPERATOR".equals(r.getInternalValue()))
                .findFirst()
                .orElseThrow();
        assertThat(operatorResult.getPermissions()).hasSize(1);
        assertThat(operatorResult.getPermissions().get(0).getPermissionId()).isEqualTo("SEPARATION_START_STOP");
    }

    @Test
    @DisplayName("findAll returns empty list when no roles exist")
    void shouldReturnEmptyListWhenNoRoles() {
        when(userRoleRepository.findAllWithPermissions()).thenReturn(List.of());

        List<RoleDTO.RoleResumeDTO> result = roleService.findAll();

        assertThat(result).isEmpty();
        verify(userMapper, never()).toRoleDTO(any());
    }

    @Test
    @DisplayName("findAll calls findAllWithPermissions on repository")
    void shouldCallFindAllWithPermissions() {
        when(userRoleRepository.findAllWithPermissions()).thenReturn(List.of());

        roleService.findAll();

        verify(userRoleRepository).findAllWithPermissions();
        verify(userRoleRepository, never()).findAll();
    }

    @Test
    @DisplayName("findAll maps each role using userMapper")
    void shouldMapEachRoleThroughMapper() {
        when(userRoleRepository.findAllWithPermissions()).thenReturn(List.of(operatorRole));
        when(userMapper.toRoleResumeDTO(operatorRole)).thenReturn(operatorDTO);

        roleService.findAll();

        verify(userMapper, times(1)).toRoleResumeDTO(operatorRole);
    }
}
