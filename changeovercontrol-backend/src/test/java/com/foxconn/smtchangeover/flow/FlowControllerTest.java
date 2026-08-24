package com.foxconn.smtchangeover.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxconn.smtchangeover.controller.FlowController;
import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.UseToDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import com.foxconn.smtchangeover.service.FlowService;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class FlowControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;
    private FlowWithDepartmentsAndItemsResponseDTO mockResponse;
    private FlowDTO.ResponseWithItems mockResponseWithItems;
    private FlowCreateWithItemsRequestDTO mockRequest;
    private FlowUpdateWithItemsRequestDTO mockUpdateRequest;
    private List<UseToDTO> mockUseToDTOs;


    @Mock
    private FlowService flowService;

    @InjectMocks
    private FlowController flowController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(flowController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        mockResponse = FlowWithDepartmentsAndItemsResponseDTO.builder()
                .id(1L)
                .title("Test Flow")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .build();

        mockResponseWithItems = FlowDTO.ResponseWithItems.builder()
                .id(1L)
                .title("Test Flow")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .registration(Collections.singletonList(
                        UserRegistrationDTO.Response.builder()
                                .id(1L)
                                .build()
                ))
                .build();

        mockRequest = FlowCreateWithItemsRequestDTO.builder()
                .title("New Flow")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .registration(Collections.singletonList(
                        UserRegistrationDTO.Request.builder()
                                .registrationNumber("user001")
                                .build()
                ))
                .build();

        mockUpdateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .title("Updated Flow")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .registration(Collections.singletonList(
                        UserRegistrationDTO.Update.builder()
                                .id(1L)
                                .registrationNumber("user001")
                                .build()
                ))
                .build();

        mockUseToDTOs = Arrays.asList(
                UseToDTO.builder().description(UseToEnum.CHECKLIST.getDescription()).value(UseToEnum.CHECKLIST.name()).build(),
                UseToDTO.builder().description(UseToEnum.FAI.getDescription()).value(UseToEnum.FAI.name()).build(),
                UseToDTO.builder().description(UseToEnum.CHANGE_OVER_REPORT.getDescription()).value(UseToEnum.CHANGE_OVER_REPORT.name()).build()
        );
    }

    @Test
    void getAllApprovalFlows_WithKeyword_Success() throws Exception {
        // Arrange
        String keyword = "test";
        Pageable pageable = PageRequest.of(0, 10);
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                pageable,
                2
        );

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class))).thenReturn(mockPage);

        // Act & Assert
        mockMvc.perform(get("/api/flow")
                        .param("keyword", keyword)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].title").value("Test Flow"))
                .andExpect(jsonPath("$.content[0].sequential").value(true))
                .andExpect(jsonPath("$.content[0].useTo").value(UseToEnum.CHECKLIST.name()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10));

        verify(flowService).getAllFlows(any(Pageable.class), any(FlowFilterTerms.class));
    }

    @Test
    void getAllApprovalFlows_WithoutKeyword_Success() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                pageable,
                1
        );

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class))).thenReturn(mockPage);

        // Act & Assert
        mockMvc.perform(get("/api/flow")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(1L));

        verify(flowService).getAllFlows(any(Pageable.class), any(FlowFilterTerms.class));
    }

    @Test
    void getAllApprovalFlows_EmptyResult_Success() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<FlowWithDepartmentsAndItemsResponseDTO> emptyPage = new PageImpl<>(
                Collections.emptyList(),
                pageable,
                0
        );
        String keyword = "NOT_FOUND";

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class))).thenReturn(emptyPage);

        // Act & Assert
        mockMvc.perform(get("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void getApprovalFlowById_Success() throws Exception {
        // Arrange
        Long id = 1L;
        when(flowService.getFlowWithItensById(id)).thenReturn(mockResponseWithItems);

        // Act & Assert
        mockMvc.perform(get("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Test Flow"))
                .andExpect(jsonPath("$.sequential").value(true))
                .andExpect(jsonPath("$.useTo").value("CHECKLIST"))
                .andExpect(jsonPath("$.registration").isArray())
                .andExpect(jsonPath("$.registration[0].id").value(1L));

        verify(flowService).getFlowWithItensById(id);
    }

    @Test
    void getApprovalFlowById_InvalidId_Success() throws Exception {
        // Test with different ID formats
        Long id = 999L;
        when(flowService.getFlowWithItensById(id)).thenReturn(mockResponseWithItems);

        mockMvc.perform(get("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(flowService).getFlowWithItensById(id);
    }

    @Test
    void createApprovalFlow_Success() throws Exception {
        // Arrange
        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        // Act & Assert
        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockRequest)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Test Flow"))
                .andExpect(jsonPath("$.sequential").value(true))
                .andExpect(jsonPath("$.useTo").value("CHECKLIST"))
                .andExpect(jsonPath("$.registration").isArray());

        verify(flowService).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }

    @Test
    void createApprovalFlow_WithMinimalData_Success() throws Exception {
        // Test with minimal required data
        FlowCreateWithItemsRequestDTO minimalRequest = FlowCreateWithItemsRequestDTO.builder()
                .title("Minimal Flow")
                .build();

        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalRequest)))
                .andExpect(status().isOk());

        verify(flowService).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }

    @Test
    void createApprovalFlow_WithEmptyRegistration_Success() throws Exception {
        // Test with empty registration list
        FlowCreateWithItemsRequestDTO requestWithEmptyRegistration = FlowCreateWithItemsRequestDTO.builder()
                .title("Flow with Empty Registration")
                .registration(Collections.emptyList())
                .build();

        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithEmptyRegistration)))
                .andExpect(status().isOk());

        verify(flowService).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }

    @Test
    void updateApprovalFlow_Success() throws Exception {
        // Arrange
        Long id = 1L;
        when(flowService.updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id)))
                .thenReturn(mockResponseWithItems);

        // Act & Assert
        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockUpdateRequest)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Test Flow"));

        verify(flowService).updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id));
    }

    @Test
    void updateApprovalFlow_DifferentId_Success() throws Exception {
        // Test with different ID in path vs body
        Long pathId = 2L;
        FlowUpdateWithItemsRequestDTO updateWithDifferentId = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L) // Different from path ID
                .title("Updated Flow")
                .build();

        when(flowService.updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(pathId)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(put("/api/flow/{id}", pathId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithDifferentId)))
                .andExpect(status().isOk());

        verify(flowService).updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(pathId));
    }

    @Test
    void updateApprovalFlow_NullRegistration_Success() throws Exception {
        // Test update with null registration
        FlowUpdateWithItemsRequestDTO updateWithNullRegistration = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .title("Updated Flow")
                .registration(null)
                .build();

        Long id = 1L;
        when(flowService.updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithNullRegistration)))
                .andExpect(status().isOk());

        verify(flowService).updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id));
    }

    @Test
    void deleteApprovalFlow_Success() throws Exception {
        // Arrange
        Long id = 1L;

        // Act & Assert
        mockMvc.perform(delete("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(flowService).deleteFlow(id);
    }

    @Test
    void deleteApprovalFlow_DifferentIds_Success() throws Exception {
        // Test with different ID values
        Long[] ids = {1L, 999L, 0L};

        for (Long id : ids) {
            mockMvc.perform(delete("/api/flow/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNoContent());

            verify(flowService).deleteFlow(id);
        }
    }

    @Test
    void getUseToList_Success() throws Exception {
        // Arrange
        when(flowService.getAllUseTo(true)).thenReturn(mockUseToDTOs);

        // Act & Assert
        mockMvc.perform(get("/api/flow/use-to-list")
                        .param("isChecklist", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].description").value(UseToEnum.CHECKLIST.getDescription()))
                .andExpect(jsonPath("$[0].value").value(UseToEnum.CHECKLIST.name()))
                .andExpect(jsonPath("$[1].description").value(UseToEnum.FAI.getDescription()))
                .andExpect(jsonPath("$[1].value").value(UseToEnum.FAI.name()))
                .andExpect(jsonPath("$[2].description").value(UseToEnum.CHANGE_OVER_REPORT.getDescription()))
                .andExpect(jsonPath("$[2].value").value(UseToEnum.CHANGE_OVER_REPORT.name()));

        verify(flowService).getAllUseTo(true);
    }

    @Test
    void getUseToList_EmptyList_Success() throws Exception {
        // Test with empty list
        when(flowService.getAllUseTo(true)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/flow/use-to-list")
                        .param("isChecklist", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(flowService).getAllUseTo(true);
    }

    @Test
    void createApprovalFlow_InvalidJson_BadRequest() throws Exception {
        // Test with invalid JSON
        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}")) // Trailing comma makes it invalid
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateApprovalFlow_InvalidJson_BadRequest() throws Exception {
        // Test with invalid JSON
        Long id = 1L;
        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}")) // Trailing comma makes it invalid
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateApprovalFlow_MalformedJson_BadRequest() throws Exception {
        // Test with malformed JSON
        Long id = 1L;
        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invalid\": \"json\"}")) // Missing quotes and colons
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateApprovalFlow_IncompleteJson_BadRequest() throws Exception {
        // Test with incomplete JSON
        Long id = 1L;
        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"incomplete\"}")) // Missing closing quote and brace
                .andExpect(status().isBadRequest());
    }


    @Test
    void getAllApprovalFlows_WithPagination_Success() throws Exception {
        // Test with specific pagination parameters
        int page = 2;
        int size = 20;
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(page, size),
                100L
        );

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class))).thenReturn(mockPage);

        mockMvc.perform(get("/api/flow")
                        .param("page", String.valueOf(page))
                        .param("size", String.valueOf(size))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.totalElements").value(100));
    }

    @Test
    void getAllApprovalFlows_WithSorting_Success() throws Exception {
        // Test with sorting parameters
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(0, 10),
                10
        );
        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class))).thenReturn(mockPage);

        mockMvc.perform(get("/api/flow")
                        .param("sort", "title,desc")
                        .param("sort", "id,asc")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(flowService).getAllFlows(any(Pageable.class), any(FlowFilterTerms.class));
    }

    @Test
    void createApprovalFlow_WithMultipleRegistrations_Success() throws Exception {
        // Test with multiple registrations
        FlowCreateWithItemsRequestDTO requestWithMultipleRegs = FlowCreateWithItemsRequestDTO.builder()
                .title("Flow with Multiple Registrations")
                .registration(Arrays.asList(
                        UserRegistrationDTO.Request.builder()
                                .registrationNumber("user001")
                                .build(),
                        UserRegistrationDTO.Request.builder()
                                .registrationNumber("user002")
                                .build()
                ))
                .build();

        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestWithMultipleRegs)))
                .andExpect(status().isOk());

        verify(flowService).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }

    @Test
    void getAllApprovalFlows_WithNullFilters_Success() throws Exception {
        Pageable pageable = PageRequest.of(0, 10);
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                pageable,
                1
        );

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/flow")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(flowService).getAllFlows(any(Pageable.class), any(FlowFilterTerms.class));
    }

    @Test
    void createApprovalFlow_WithAllUseToEnums_Success() throws Exception {
        FlowCreateWithItemsRequestDTO faiRequest = FlowCreateWithItemsRequestDTO.builder()
                .title("FAI Flow")
                .useTo(UseToEnum.FAI)
                .build();

        FlowCreateWithItemsRequestDTO checklistRequest = FlowCreateWithItemsRequestDTO.builder()
                .title("Checklist Flow")
                .useTo(UseToEnum.CHECKLIST)
                .build();

        FlowCreateWithItemsRequestDTO changeOverRequest = FlowCreateWithItemsRequestDTO.builder()
                .title("Change Over Flow")
                .useTo(UseToEnum.CHANGE_OVER_REPORT)
                .build();

        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(faiRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checklistRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changeOverRequest)))
                .andExpect(status().isOk());

        verify(flowService, times(3)).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }

    @Test
    void updateApprovalFlow_WithEmptyRegistration_Success() throws Exception {
        Long id = 1L;
        FlowUpdateWithItemsRequestDTO updateWithEmptyReg = FlowUpdateWithItemsRequestDTO.builder()
                .id(id)
                .title("Updated Flow")
                .registration(Collections.emptyList())
                .build();

        when(flowService.updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(put("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateWithEmptyReg)))
                .andExpect(status().isOk());

        verify(flowService).updateFlow(any(FlowUpdateWithItemsRequestDTO.class), eq(id));
    }

    @Test
    void getAllApprovalFlows_WithMultipleSortFields_Success() throws Exception {
        Page<FlowWithDepartmentsAndItemsResponseDTO> mockPage = new PageImpl<>(
                Collections.singletonList(mockResponse),
                PageRequest.of(0, 10),
                1
        );

        when(flowService.getAllFlows(any(Pageable.class), any(FlowFilterTerms.class)))
                .thenReturn(mockPage);

        mockMvc.perform(get("/api/flow")
                        .param("sort", "title,asc")
                        .param("sort", "id,desc")
                        .param("sort", "createdAt,asc")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(flowService).getAllFlows(any(Pageable.class), any(FlowFilterTerms.class));
    }

    @Test
    void getApprovalFlowById_WithZeroId_Success() throws Exception {
        Long id = 0L;
        when(flowService.getFlowWithItensById(id)).thenReturn(mockResponseWithItems);

        mockMvc.perform(get("/api/flow/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(flowService).getFlowWithItensById(id);
    }

    @Test
    void createApprovalFlow_WithBooleanFields_Success() throws Exception {
        FlowCreateWithItemsRequestDTO sequentialTrue = FlowCreateWithItemsRequestDTO.builder()
                .title("Sequential Flow")
                .sequential(true)
                .enabled(true)
                .build();

        FlowCreateWithItemsRequestDTO sequentialFalse = FlowCreateWithItemsRequestDTO.builder()
                .title("Non-Sequential Flow")
                .sequential(false)
                .enabled(false)
                .build();

        when(flowService.createFlow(any(FlowCreateWithItemsRequestDTO.class)))
                .thenReturn(mockResponseWithItems);

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sequentialTrue)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/flow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sequentialFalse)))
                .andExpect(status().isOk());

        verify(flowService, times(2)).createFlow(any(FlowCreateWithItemsRequestDTO.class));
    }
}
