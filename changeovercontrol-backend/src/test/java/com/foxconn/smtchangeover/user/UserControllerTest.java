package com.foxconn.smtchangeover.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foxconn.smtchangeover.controller.UserController;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.MultiValueMap;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserController tests")
class UserControllerTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private MockMvc mockMvc;

    @Mock private UserService userService;
    @InjectMocks private UserController userController;

    private UserDTO.Response mockResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(userController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        mockResponse = UserDTO.Response.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .status(UserStatus.ACTIVE)
                .userRoles(List.of("ROLE_OPERATOR"))
                .build();
    }

    // ---- POST /api/users ----

    @Test
    @DisplayName("POST /api/users returns 201 and created user")
    void shouldCreateUserAndReturn201() throws Exception {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .build();

        when(userService.create(any(UserDTO.Request.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.registrationNumber").value("emp001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(userService).create(any(UserDTO.Request.class));
    }

    @Test
    @DisplayName("POST /api/users with departments and roles returns 201")
    void shouldCreateUserWithDepartmentsAndRoles() throws Exception {
        UserDTO.Request request = UserDTO.Request.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .departmentIdList(List.of(1L, 2L))
                .roles(List.of(new UserDTO.UserRoleRequest(1, 1L)))
                .defaultLanguage("pt-BR")
                .build();

        when(userService.create(any(UserDTO.Request.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(userService).create(any(UserDTO.Request.class));
    }

    @Test
    @DisplayName("POST /api/users with malformed JSON returns 400")
    void shouldReturn400ForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json}"))
                .andExpect(status().isBadRequest());
    }

    // ---- GET /api/users ----

    @Test
    @DisplayName("GET /api/users with keyword returns 200 and page")
    void shouldFindAllUsersWithKeyword() throws Exception {
        Page<UserDTO.Response> page = new PageImpl<>(
                List.of(mockResponse), PageRequest.of(0, 10), 1);

        when(userService.findAll(eq("john"), any(Pageable.class), any(MultiValueMap.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/users")
                        .param("keyword", "john")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].registrationNumber").value("emp001"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(userService).findAll(eq("john"), any(Pageable.class), any(MultiValueMap.class));
    }

    @Test
    @DisplayName("GET /api/users without keyword returns empty page")
    void shouldReturnEmptyPageWithoutKeyword() throws Exception {
        when(userService.findAll(isNull(), any(Pageable.class), any(MultiValueMap.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @DisplayName("GET /api/users with filters passes them to service")
    void shouldPassFiltersToService() throws Exception {
        when(userService.findAll(any(), any(Pageable.class), any(MultiValueMap.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/users")
                        .param("keyword", "john")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk());

        verify(userService).findAll(any(), any(Pageable.class), any(MultiValueMap.class));
    }

    // ---- GET /api/users/{registrationNumber} ----

    @Test
    @DisplayName("GET /api/users/{id} returns 200 and user")
    void shouldFindUserById() throws Exception {
        when(userService.findByRegistrationNumber("emp001")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/users/emp001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("emp001"))
                .andExpect(jsonPath("$.fullName").value("John Doe"));

        verify(userService).findByRegistrationNumber("emp001");
    }

    // ---- PUT /api/users/{registrationNumber} ----

    @Test
    @DisplayName("PUT /api/users/{id} returns 200 and updated user")
    void shouldUpdateUser() throws Exception {
        UserDTO.Update request = UserDTO.Update.builder()
                .fullName("Updated Name")
                .corporateEmail("updated@foxconn.com")
                .build();

        when(userService.update(eq("emp001"), any(UserDTO.Update.class))).thenReturn(mockResponse);

        mockMvc.perform(put("/api/users/emp001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("emp001"));

        verify(userService).update(eq("emp001"), any(UserDTO.Update.class));
    }

    @Test
    @DisplayName("PUT /api/users/{id} with departments and roles returns 200")
    void shouldUpdateUserWithDepartmentsAndRoles() throws Exception {
        UserDTO.Update request = UserDTO.Update.builder()
                .departmentIdList(List.of(1L))
                .roles(List.of(new UserDTO.UserRoleRequest(2, 1L)))
                .defaultLanguage("en-US")
                .build();

        when(userService.update(eq("emp001"), any(UserDTO.Update.class))).thenReturn(mockResponse);

        mockMvc.perform(put("/api/users/emp001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(userService).update(eq("emp001"), any(UserDTO.Update.class));
    }

    @Test
    @DisplayName("PUT /api/users/{id} with malformed JSON returns 400")
    void shouldReturn400ForMalformedUpdateJson() throws Exception {
        mockMvc.perform(put("/api/users/emp001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid}"))
                .andExpect(status().isBadRequest());
    }

    // ---- PATCH /api/users/{registrationNumber}/status ----

    @Test
    @DisplayName("PATCH /api/users/{id}/status returns 200 and updated user")
    void shouldUpdateUserStatus() throws Exception {
        UserDTO.UpdateStatus request = UserDTO.UpdateStatus.builder()
                .status(UserStatus.INACTIVE)
                .build();

        when(userService.updateStatus(eq("emp001"), any(UserDTO.UpdateStatus.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(patch("/api/users/emp001/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("emp001"));

        verify(userService).updateStatus(eq("emp001"), any(UserDTO.UpdateStatus.class));
    }

    @Test
    @DisplayName("PATCH /api/users/{id}/status to ACTIVE returns 200")
    void shouldUpdateUserStatusToActive() throws Exception {
        UserDTO.UpdateStatus request = UserDTO.UpdateStatus.builder()
                .status(UserStatus.ACTIVE)
                .build();

        when(userService.updateStatus(eq("emp001"), any(UserDTO.UpdateStatus.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(patch("/api/users/emp001/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
