package com.foxconn.smtchangeover.bom;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxconn.smtchangeover.audit.AuditingDateTimeProvider;
import com.foxconn.smtchangeover.controller.BomController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.bom.BomPartNumberDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.history.BomHistoryService;
import com.foxconn.smtchangeover.security.JwtTokenProvider;
import com.foxconn.smtchangeover.service.BomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BomController.class)
@Import(AuditingDateTimeProvider.class)
public class BomControllerTest {

    private static final String API_BOMS = "/api/boms";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BomService bomService;

    @MockitoBean
    private BomHistoryService bomHistoryService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private com.foxconn.smtchangeover.repository.UserRepository userRepository;

    @MockitoBean
    private List<com.foxconn.smtchangeover.exceptions.strategies.ExceptionHandlerStrategy> exceptionHandlerStrategies;

    @MockitoBean
    private com.foxconn.smtchangeover.exceptions.strategies.DefaultExeptionStrategy defaultExeptionStrategy;

    @MockitoBean
    private org.springframework.data.jpa.mapping.JpaMetamodelMappingContext jpaMetamodelMappingContext;

    private BomResponseDTO bomResponseDTO;

    @BeforeEach
    void setUp() {
        bomResponseDTO = BomResponseDTO.builder()
                .id(1L)
                .externalIdBom(100L)
                .partNumber("PN-ABC")
                .fileName("test.xlsx")
                .createUser("test.user")
                .uploadedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockUser
    @DisplayName("POST /upload - Deve criar uma BOM externa com sucesso")
    void receiveBomFromExternalSystemWithFile_deveRetornarCreated() throws Exception {
        // ARRANGE
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "content".getBytes()
        );

        when(bomService.receiveFromExternalSystem(any())).thenReturn(bomResponseDTO);

        // ACT & ASSERT
        mockMvc.perform(multipart(API_BOMS + "/upload")
                        .file(file)
                        .param("externalIdBom", "100")
                        .param("partNumber", "PN-ABC")
                        .param("boardRevision", "REV-A")
                        .param("bomRevision", "BOM-001")
                        .param("createUser", "test.user")
                        .param("groups", "GROUP-A")
                        .with(csrf())
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.partNumber", is("PN-ABC")));

        verify(bomService, times(1)).receiveFromExternalSystem(any());
    }

    @Test
    @WithMockUser
    @DisplayName("POST /upload - Deve retornar CONFLICT se a BOM já existir")
    void receiveBomFromExternalSystemWithFile_deveRetornarConflict_quandoExistir() throws Exception {
        // ARRANGE
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "content".getBytes()
        );

        when(bomService.receiveFromExternalSystem(any()))
                .thenThrow(new ResourceAlreadyExistsException("BOM already exists"));

        // ACT & ASSERT
        mockMvc.perform(multipart(API_BOMS + "/upload")
                        .file(file)
                        .param("externalIdBom", "100")
                        .param("partNumber", "PN-ABC")
                        .param("boardRevision", "REV-A")
                        .param("bomRevision", "BOM-001")
                        .param("createUser", "test.user")
                        .param("groups", "GROUP-A")
                        .with(csrf())
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isConflict());

        verify(bomService, times(1)).receiveFromExternalSystem(any());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /current - Deve retornar página de BOMs atuais")
    void listCurrentBoms_deveRetornarPagina() throws Exception {
        // ARRANGE
        Page<BomResponseDTO> page = new PageImpl<>(Arrays.asList(bomResponseDTO), PageRequest.of(0, 10), 1);
        when(bomService.getCurrentBoms(any(), any(), any(), any())).thenReturn(page);

        // ACT & ASSERT
        mockMvc.perform(get(API_BOMS + "/current")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].partNumber", is("PN-ABC")));

        verify(bomService, times(1)).getCurrentBoms(any(), any(), any(), any());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /{bomId}/download - Deve retornar o arquivo para download")
    void downloadBomFile_deveRetornarArquivo() throws Exception {
        // ARRANGE
        byte[] fileContent = "conteudo binário do arquivo".getBytes();
        when(bomService.downloadBomFile(eq(1L))).thenReturn(fileContent);
        when(bomService.getBomFileName(eq(1L))).thenReturn("BOM_1_PN-ABC.xlsx");

        // ACT & ASSERT
        mockMvc.perform(get(API_BOMS + "/{bomId}/download", 1L))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"BOM_1_PN-ABC.xlsx\""))
                .andExpect(content().bytes(fileContent));

        verify(bomService, times(1)).downloadBomFile(eq(1L));
        verify(bomService, times(1)).getBomFileName(eq(1L));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /version-history/{bomId} - Deve retornar o histórico de versões")
    void getBomVersionHistory_deveRetornarHistorico() throws Exception {
        // ARRANGE
        HistoryDTO historyDTO = HistoryDTO.builder()
                .username("test.user")
                .revisionDate(LocalDateTime.now())
                .message("Criação de BOM")
                .build();
        
        Page<HistoryDTO> historyPage = new PageImpl<>(Collections.singletonList(historyDTO));
        
        when(bomService.getPartNumberByBomId(eq(1L))).thenReturn("PN-ABC");
        when(bomHistoryService.getBomHistory(eq("PN-ABC"), any())).thenReturn(historyPage);

        // ACT & ASSERT
        mockMvc.perform(get(API_BOMS + "/version-history/{bomId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].message", is("Criação de BOM")));

        verify(bomService, times(1)).getPartNumberByBomId(eq(1L));
        verify(bomHistoryService, times(1)).getBomHistory(eq("PN-ABC"), any());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /part-numbers - Deve retornar lista de part numbers distintos")
    void getAllDistinctPartNumbers_deveRetornarLista() throws Exception {
        // ARRANGE
        List<String> partNumbers = Arrays.asList("PN-ABC", "PN-DEF", "PN-XYZ");
        when(bomService.getDistinctPartNumbers()).thenReturn(partNumbers);

        // ACT & ASSERT
        mockMvc.perform(get(API_BOMS + "/part-numbers")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].partNumber", is("PN-ABC")))
                .andExpect(jsonPath("$[1].partNumber", is("PN-DEF")))
                .andExpect(jsonPath("$[2].partNumber", is("PN-XYZ")));

        verify(bomService, times(1)).getDistinctPartNumbers();
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar sem autenticação")
    void downloadBomFile_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ACT & ASSERT
        mockMvc.perform(get(API_BOMS + "/{bomId}/download", 1L))
                .andExpect(status().isUnauthorized());

        verify(bomService, never()).downloadBomFile(any());
    }
}
