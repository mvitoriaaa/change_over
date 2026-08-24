package com.foxconn.smtchangeover.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxconn.smtchangeover.controller.RegisterController;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.enums.ResourceCategory;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.GlobalApiExceptionHandler;
import com.foxconn.smtchangeover.exceptions.strategies.DefaultExeptionStrategy;
import com.foxconn.smtchangeover.exceptions.strategies.EntityNotFoundExceptionStrategy;
import com.foxconn.smtchangeover.exceptions.strategies.ExceptionHandlerStrategy;
import com.foxconn.smtchangeover.exceptions.strategies.MethodArgumentNotValidExceptionStrategy;
import com.foxconn.smtchangeover.mapper.FlowMapper;
import com.foxconn.smtchangeover.service.RegisterService;
import com.foxconn.smtchangeover.service.ResourceService;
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
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RegisterController — Resource endpoints tests")
class RegisterControllerResourceTest {

    private MockMvc mockMvc;

    @Mock
    private RegisterService registerService;

    @Mock
    private FlowMapper flowMapper;

    @Mock
    private ResourceService resourceService;

    @InjectMocks
    private RegisterController registerController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        List<ExceptionHandlerStrategy> strategies = new ArrayList<>();
        strategies.add(new EntityNotFoundExceptionStrategy());
        strategies.add(new MethodArgumentNotValidExceptionStrategy());
        DefaultExeptionStrategy defaultStrategy = new DefaultExeptionStrategy();
        GlobalApiExceptionHandler exceptionHandler = new GlobalApiExceptionHandler(strategies, defaultStrategy);

        mockMvc = MockMvcBuilders
                .standaloneSetup(registerController)
                .setControllerAdvice(exceptionHandler)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        objectMapper = new ObjectMapper();
    }

    // ---- GET /api/register/resource ----

    @Test
    @DisplayName("GET /api/register/resource deve retornar página de recursos filtrados por descrição")
    void shouldSearchResourcesByDescriptionSuccessfully() throws Exception {
        ResourceResponseDTO response = buildResponseDTO(1L, "Parafuso M8", true);
        Page<ResourceResponseDTO> page = new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1);

        when(resourceService.searchByDescription(eq("Parafuso"), any())).thenReturn(page);


        mockMvc.perform(get("/api/register/resource")
                        .param("description", "Parafuso")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].description").value("Parafuso M8"))
                .andExpect(jsonPath("$.content[0].enable").value(true))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(resourceService).searchByDescription(eq("Parafuso"), any());
    }

    @Test
    @DisplayName("GET /api/register/resource sem parâmetro deve retornar todos os recursos paginados")
    void shouldReturnAllResourcesWhenDescriptionIsEmpty() throws Exception {
        ResourceResponseDTO r1 = buildResponseDTO(1L, "Arruelas", true);
        ResourceResponseDTO r2 = buildResponseDTO(2L, "Parafusos", false);
        Page<ResourceResponseDTO> page = new PageImpl<>(List.of(r1, r2), PageRequest.of(0, 10), 2);

        when(resourceService.searchByDescription(eq(""), any())).thenReturn(page);

        mockMvc.perform(get("/api/register/resource")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));

        verify(resourceService).searchByDescription(eq(""), any());
    }

    @Test
    @DisplayName("GET /api/register/resource deve retornar página vazia quando nenhum recurso found")
    void shouldReturnEmptyPageWhenNoResourceFound() throws Exception {
        Page<ResourceResponseDTO> emptyPage = Page.empty(PageRequest.of(0, 10));

        when(resourceService.searchByDescription(eq("xyz"), any())).thenReturn(emptyPage);

        mockMvc.perform(get("/api/register/resource")
                        .param("description", "xyz")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // ---- PATCH /api/register/resource/{id}/toggle-enable ----

    @Test
    @DisplayName("PATCH /api/register/resource/{id}/toggle-enable deve alternar de true para false")
    void shouldToggleResourceEnableFromTrueToFalse() throws Exception {
        ResourceResponseDTO response = buildResponseDTO(1L, "Parafuso M8", false);

        when(resourceService.toggleEnable(1L)).thenReturn(response);

        mockMvc.perform(patch("/api/register/resource/1/toggle-enable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.description").value("Parafuso M8"))
                .andExpect(jsonPath("$.enable").value(false));

        verify(resourceService).toggleEnable(1L);
    }

    @Test
    @DisplayName("PATCH /api/register/resource/{id}/toggle-enable deve alternar de false para true")
    void shouldToggleResourceEnableFromFalseToTrue() throws Exception {
        ResourceResponseDTO response = buildResponseDTO(2L, "Arruela", true);

        when(resourceService.toggleEnable(2L)).thenReturn(response);

        mockMvc.perform(patch("/api/register/resource/2/toggle-enable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.enable").value(true));

        verify(resourceService).toggleEnable(2L);
    }

    @Test
    @DisplayName("PATCH /api/register/resource/{id}/toggle-enable deve retornar 404 quando recurso não encontrado")
    void shouldReturn404WhenToggleResourceNotFound() throws Exception {
        when(resourceService.toggleEnable(99L))
                .thenThrow(new EntityNotFoundException("Recurso não encontrado com id: 99"));

        mockMvc.perform(patch("/api/register/resource/99/toggle-enable"))
                .andExpect(status().isNotFound());

        verify(resourceService).toggleEnable(99L);
    }

    // ---- PUT /api/register/resource/{id} ----

    @Test
    @DisplayName("PUT /api/register/resource/{id} deve atualizar a descrição com sucesso")
    void shouldUpdateResourceDescriptionSuccessfully() throws Exception {
        ResourceRequestDTO request = new ResourceRequestDTO();
        request.setDescription("Parafuso M10 Inox");
        request.setCategory(ResourceCategory.MATERIAL);

        ResourceResponseDTO response = buildResponseDTO(1L, "Parafuso M10 Inox", true);

        when(resourceService.updateDescription(eq(1L), any(ResourceRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put("/api/register/resource/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.description").value("Parafuso M10 Inox"))
                .andExpect(jsonPath("$.enable").value(true));

        verify(resourceService).updateDescription(eq(1L), any(ResourceRequestDTO.class));
    }

    @Test
    @DisplayName("PUT /api/register/resource/{id} deve retornar 400 quando descrição está em branco")
    void shouldReturn400WhenDescriptionIsBlank() throws Exception {
        ResourceRequestDTO request = new ResourceRequestDTO();
        request.setDescription("");

        mockMvc.perform(put("/api/register/resource/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(resourceService);
    }

    @Test
    @DisplayName("PUT /api/register/resource/{id} deve retornar 404 quando recurso não encontrado")
    void shouldReturn404WhenUpdateResourceNotFound() throws Exception {
        ResourceRequestDTO request = new ResourceRequestDTO();
        request.setDescription("Novo nome");
        request.setCategory(ResourceCategory.MATERIAL);

        when(resourceService.updateDescription(eq(99L), any(ResourceRequestDTO.class)))
                .thenThrow(new EntityNotFoundException("Recurso não encontrado com id: 99"));

        mockMvc.perform(put("/api/register/resource/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(resourceService).updateDescription(eq(99L), any(ResourceRequestDTO.class));
    }

    // ---- Helpers ----

    private ResourceResponseDTO buildResponseDTO(Long id, String description, boolean enable) {
        ResourceResponseDTO dto = new ResourceResponseDTO();
        dto.setId(id);
        dto.setDescription(description);
        dto.setEnable(enable);
        return dto;
    }
}
