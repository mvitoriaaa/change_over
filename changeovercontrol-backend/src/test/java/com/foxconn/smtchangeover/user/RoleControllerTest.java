package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.controller.RoleController;
import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.service.RoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RoleController tests")
class RoleControllerTest {

    private MockMvc mockMvc;

    @Mock private RoleService roleService;
    @InjectMocks private RoleController roleController;

    private List<RoleDTO.RoleResumeDTO> mockRoles;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(roleController).build();

        mockRoles = List.of(
                RoleDTO.RoleResumeDTO.builder()
                        .roleId(1)
                        .displayName("Operador")
                        .internalValue("ROLE_OPERATOR")
                        .permissions(List.of(
                                RoleDTO.RolePermissionDTO.builder()
                                        .permissionId("SEPARATION_START_STOP")
                                        .description("Iniciar/Finalizar Separação")
                                        .build()
                        ))
                        .build(),
                RoleDTO.RoleResumeDTO.builder()
                        .roleId(5)
                        .displayName("Admin")
                        .internalValue("ROLE_ADMIN")
                        .permissions(List.of(
                                RoleDTO.RolePermissionDTO.builder()
                                        .permissionId("SYSTEM_FULL_CONTROL")
                                        .description("Controle total do sistema")
                                        .build()
                        ))
                        .build()
        );
    }

    @Test
    @DisplayName("GET /api/roles returns 200 with all roles and permissions")
    void shouldReturnAllRoles() throws Exception {
        when(roleService.findAll()).thenReturn(mockRoles);

        mockMvc.perform(get("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].roleId").value(1))
                .andExpect(jsonPath("$[0].displayName").value("Operador"))
                .andExpect(jsonPath("$[0].internalValue").value("ROLE_OPERATOR"))
                .andExpect(jsonPath("$[0].permissions").isArray())
                .andExpect(jsonPath("$[0].permissions[0].permissionId").value("SEPARATION_START_STOP"))
                .andExpect(jsonPath("$[1].internalValue").value("ROLE_ADMIN"));

        verify(roleService).findAll();
    }

    @Test
    @DisplayName("GET /api/roles returns 200 with empty list when no roles")
    void shouldReturnEmptyListWhenNoRoles() throws Exception {
        when(roleService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(roleService).findAll();
    }

    @Test
    @DisplayName("GET /api/roles calls roleService.findAll once")
    void shouldCallFindAllOnce() throws Exception {
        when(roleService.findAll()).thenReturn(mockRoles);

        mockMvc.perform(get("/api/roles")).andExpect(status().isOk());

        verify(roleService, times(1)).findAll();
    }

    @Test
    @DisplayName("GET /api/roles includes permissionId in permissions")
    void shouldIncludePermissionIdInResponse() throws Exception {
        when(roleService.findAll()).thenReturn(mockRoles);

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].permissions[0].permissionId").value("SYSTEM_FULL_CONTROL"))
                .andExpect(jsonPath("$[1].permissions[0].description").value("Controle total do sistema"));
    }
}
