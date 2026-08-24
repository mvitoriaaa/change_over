package com.foxconn.smtchangeover.absenceSign;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foxconn.smtchangeover.controller.AbsenceSignController;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.service.AbsenceSignService;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AbsenceSignControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private MockMvc mockMvc;
    private AbsenceSignResponseWithRegistrationsDTO mockResponse;
    private AbsenceSignRequestWithRegistrationsDTO mockRequest;
    private AbsenceSignDTO.UpdateWithRegistrations mockUpdateRequest;

    @Mock
    private AbsenceSignService absenceSignService;

    @InjectMocks
    private AbsenceSignController absenceSignController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(absenceSignController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        UserDTO.Resume tempUser = UserDTO.Resume.builder()
                .registrationNumber("user001")
                .fullName("Temporary User")
                .build();

        mockResponse = AbsenceSignResponseWithRegistrationsDTO.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .createdBy("admin")
                .createdAt(LocalDateTime.now())
                .temporaryRegistrations(Collections.singletonList(
                        TemporaryRegistrationDTO.Response.builder()
                                .id(1L)
                                .user(tempUser)
                                .createdBy("admin")
                                .createdAt(LocalDateTime.now())
                                .build()
                ))
                .build();

        mockRequest = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .registrationId(1L)
                .temporaryRegistrationsNumbers(List.of("user001"))
                .build();

        mockUpdateRequest = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 2, 1))
                .endDate(LocalDate.of(2024, 2, 28))
                .temporaryRegistrationsNumbers(List.of("user001"))
                .build();
    }

    @Test
    void getAllAbsenceSigns_WithKeyword_Success() throws Exception {
        String keyword = "test";
        Long registrationId = 1L;
        Pageable pageable = PageRequest.of(0, 10);
        Page<AbsenceSignResponseWithRegistrationsDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                pageable,
                1
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(eq(registrationId), eq(keyword), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/absence")
                        .param("keyword", keyword)
                        .param("registrationId", String.valueOf(registrationId))
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(absenceSignService).getAllAbsenceSignByUserRegistration(eq(registrationId), eq(keyword), any(MultiValueMap.class), any(Pageable.class));
    }

    @Test
    void getAllAbsenceSigns_WithoutKeyword_Success() throws Exception {
        Long registrationId = 1L;
        Pageable pageable = PageRequest.of(0, 10);
        Page<AbsenceSignResponseWithRegistrationsDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                pageable,
                1
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(eq(registrationId), eq(null), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/absence")
                        .param("registrationId", String.valueOf(registrationId))
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray());

        verify(absenceSignService).getAllAbsenceSignByUserRegistration(eq(registrationId), eq(null), any(MultiValueMap.class), any(Pageable.class));
    }

    @Test
    void getAllAbsenceSigns_EmptyResult_Success() throws Exception {
        Long registrationId = 1L;
        Pageable pageable = PageRequest.of(0, 10);
        Page<AbsenceSignResponseWithRegistrationsDTO> emptyPage = new PageImpl<>(
                Collections.emptyList(),
                pageable,
                0
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/absence")
                        .param("registrationId", String.valueOf(registrationId))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void getAbsenceSignById_Success() throws Exception {
        Long id = 1L;
        when(absenceSignService.getAbsenceSignById(id)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.temporaryRegistrations").isArray())
                .andExpect(jsonPath("$.temporaryRegistrations[0].id").value(1L));

        verify(absenceSignService).getAbsenceSignById(id);
    }

    @Test
    void getAbsenceSignById_DifferentId_Success() throws Exception {
        Long id = 999L;
        when(absenceSignService.getAbsenceSignById(id)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(absenceSignService).getAbsenceSignById(id);
    }

    @Test
    void createAbsenceSign_Success() throws Exception {
        when(absenceSignService.createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockRequest)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.temporaryRegistrations").isArray());

        verify(absenceSignService).createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class));
    }

    @Test
    void createAbsenceSign_WithMinimalData_Success() throws Exception {
        AbsenceSignRequestWithRegistrationsDTO minimalRequest = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .registrationId(1L)
                .build();

        when(absenceSignService.createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalRequest)))
                .andExpect(status().isOk());

        verify(absenceSignService).createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class));
    }

    @Test
    void createAbsenceSign_WithEmptyTemporaryRegistrations_Success() throws Exception {
        AbsenceSignRequestWithRegistrationsDTO requestWithEmptyRegistrations = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .registrationId(1L)
                .temporaryRegistrationsNumbers(Collections.emptyList())
                .build();

        when(absenceSignService.createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithEmptyRegistrations)))
                .andExpect(status().isOk());

        verify(absenceSignService).createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class));
    }

    @Test
    void updateAbsenceSign_Success() throws Exception {
        Long id = 1L;
        when(absenceSignService.updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockUpdateRequest)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L));

        verify(absenceSignService).updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id));
    }

    @Test
    void updateAbsenceSign_DifferentId_Success() throws Exception {
        Long pathId = 2L;
        AbsenceSignDTO.UpdateWithRegistrations updateWithDifferentId = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 2, 1))
                .build();

        when(absenceSignService.updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(pathId)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/absence/{id}", pathId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithDifferentId)))
                .andExpect(status().isOk());

        verify(absenceSignService).updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(pathId));
    }

    @Test
    void updateAbsenceSign_NullTemporaryRegistrations_Success() throws Exception {
        AbsenceSignDTO.UpdateWithRegistrations updateWithNullRegistrations = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 2, 1))
                .temporaryRegistrationsNumbers(null)
                .build();

        Long id = 1L;
        when(absenceSignService.updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithNullRegistrations)))
                .andExpect(status().isOk());

        verify(absenceSignService).updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id));
    }

    @Test
    void deleteAbsenceSign_Success() throws Exception {
        Long id = 1L;

        mockMvc.perform(delete("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(absenceSignService).deleteAbsenceSign(id);
    }

    @Test
    void deleteAbsenceSign_DifferentIds_Success() throws Exception {
        Long[] ids = {1L, 999L, 0L};

        for (Long id : ids) {
            mockMvc.perform(delete("/api/absence/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNoContent());

            verify(absenceSignService).deleteAbsenceSign(id);
        }
    }

    @Test
    void createAbsenceSign_InvalidJson_BadRequest() throws Exception {
        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateAbsenceSign_InvalidJson_BadRequest() throws Exception {
        Long id = 1L;
        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateAbsenceSign_MalformedJson_BadRequest() throws Exception {
        Long id = 1L;
        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllAbsenceSigns_WithPagination_Success() throws Exception {
        Long registrationId = 1L;
        int page = 2;
        int size = 20;
        Page<AbsenceSignResponseWithRegistrationsDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(page, size),
                100L
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/absence")
                        .param("registrationId", String.valueOf(registrationId))
                        .param("page", String.valueOf(page))
                        .param("size", String.valueOf(size))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(page))
                .andExpect(jsonPath("$.size").value(size));
    }

    @Test
    void getAllAbsenceSigns_WithSorting_Success() throws Exception {
        Long registrationId = 1L;
        Page<AbsenceSignResponseWithRegistrationsDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(0, 10),
                1
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/absence")
                        .param("registrationId", String.valueOf(registrationId))
                        .param("sort", "startDate,desc")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(absenceSignService).getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class));
    }

    @Test
    void createAbsenceSign_WithMultipleTemporaryRegistrations_Success() throws Exception {
        AbsenceSignRequestWithRegistrationsDTO requestWithMultiple = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .registrationId(1L)
                .temporaryRegistrationsNumbers(List.of("user001", "user002"))
                .build();

        when(absenceSignService.createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithMultiple)))
                .andExpect(status().isOk());

        verify(absenceSignService).createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class));
    }

    @Test
    void getAllAbsenceSigns_WithMultipleSortFields_Success() throws Exception {
        Long registrationId = 1L;
        Page<AbsenceSignResponseWithRegistrationsDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(0, 10),
                1
        );

        when(absenceSignService.getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/absence")
                        .param("registrationId", String.valueOf(registrationId))
                        .param("sort", "startDate,asc")
                        .param("sort", "id,desc")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(absenceSignService).getAllAbsenceSignByUserRegistration(any(), any(), any(MultiValueMap.class), any(Pageable.class));
    }

    @Test
    void getAbsenceSignById_WithZeroId_Success() throws Exception {
        Long id = 0L;
        when(absenceSignService.getAbsenceSignById(id)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(absenceSignService).getAbsenceSignById(id);
    }

    @Test
    void updateAbsenceSign_WithEmptyTemporaryRegistrations_Success() throws Exception {
        Long id = 1L;
        AbsenceSignDTO.UpdateWithRegistrations updateWithEmpty = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .id(id)
                .startDate(LocalDate.of(2024, 2, 1))
                .temporaryRegistrationsNumbers(Collections.emptyList())
                .build();

        when(absenceSignService.updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithEmpty)))
                .andExpect(status().isOk());

        verify(absenceSignService).updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id));
    }

    @Test
    void createAbsenceSign_WithNullEndDate_Success() throws Exception {
        AbsenceSignRequestWithRegistrationsDTO requestWithNullEndDate = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(null)
                .registrationId(1L)
                .build();

        when(absenceSignService.createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/absence")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithNullEndDate)))
                .andExpect(status().isOk());

        verify(absenceSignService).createAbsenceSign(any(AbsenceSignRequestWithRegistrationsDTO.class));
    }

    @Test
    void updateAbsenceSign_WithNullEndDate_Success() throws Exception {
        Long id = 1L;
        AbsenceSignDTO.UpdateWithRegistrations updateWithNullEndDate = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .id(id)
                .startDate(LocalDate.of(2024, 2, 1))
                .endDate(null)
                .build();

        when(absenceSignService.updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/absence/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithNullEndDate)))
                .andExpect(status().isOk());

        verify(absenceSignService).updateAbsenceSign(any(AbsenceSignDTO.UpdateWithRegistrations.class), eq(id));
    }
}
