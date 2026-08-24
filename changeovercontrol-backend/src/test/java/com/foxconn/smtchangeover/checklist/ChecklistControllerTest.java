package com.foxconn.smtchangeover.checklist;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foxconn.smtchangeover.controller.ChecklistController;
import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.exceptions.GlobalApiExceptionHandler;
import com.foxconn.smtchangeover.exceptions.strategies.DefaultExeptionStrategy;
import com.foxconn.smtchangeover.exceptions.strategies.ExceptionHandlerStrategy;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.service.ChecklistService;
import com.foxconn.smtchangeover.service.CrudChecklistItensService;
import com.foxconn.smtchangeover.service.UserResgistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChecklistControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ChecklistService checklistService;

    @Mock
    private CrudChecklistItensService crudChecklistItensService;

    @Mock
    private UserResgistrationService usersApprovalsService;

    @InjectMocks
    private ChecklistController checklistController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        List<ExceptionHandlerStrategy> strategies = new ArrayList<>();
        DefaultExeptionStrategy defaultStrategy = new DefaultExeptionStrategy();
        GlobalApiExceptionHandler exceptionHandler = new GlobalApiExceptionHandler(strategies, defaultStrategy);

        mockMvc = MockMvcBuilders
                .standaloneSetup(checklistController)
                .setControllerAdvice(exceptionHandler)
                .build();

        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Test
    void shouldCreateItensChecklistSuccessfully() throws Exception {
        LocalTime activityTime = LocalTime.of(1, 30, 0);
        ItensChecklistRequestDTO requestDTO = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .postId(1L)
                .departmentId(1L)
                .description("Test Item")
                .position(1L)
                .activityTime(activityTime)
                .build();

        ItensChecklistResponseDTO responseDTO = ItensChecklistResponseDTO.builder()
                .id(1L)
                .checklistName("Test Checklist")
                .postName("Test Post")
                .departmentName("Test Department")
                .description("Test Item")
                .position(1L)
                .activityTime(activityTime)
                .build();

        when(crudChecklistItensService.createItensChecklist(any(ItensChecklistRequestDTO.class)))
                .thenReturn(responseDTO);

        mockMvc.perform(post("/api/checklist/itens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.checklistName").value("Test Checklist"))
                .andExpect(jsonPath("$.postName").value("Test Post"))
                .andExpect(jsonPath("$.departmentName").value("Test Department"))
                .andExpect(jsonPath("$.description").value("Test Item"))
                .andExpect(jsonPath("$.position").value(1))
                .andExpect(jsonPath("$.activityTime").value("01:30:00"));
    }

    @Test
    void shouldReturnBadRequestWhenMissingRequiredFields() throws Exception {
        ItensChecklistRequestDTO requestDTO = ItensChecklistRequestDTO.builder()
                .description("Test Item")
                .build();

        mockMvc.perform(post("/api/checklist/itens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenInvalidActivityTime() throws Exception {
        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .totalTime(LocalTime.of(23, 0, 0))
                .build();

        List<ItensChecklistRequestDTO> itensChecklist = List.of(
                ItensChecklistRequestDTO.builder()
                        .postId(1L)
                        .departmentId(1L)
                        .description("Test Item")
                        .position(1L)
                        .activityTime(LocalTime.of(23, 0, 0))
                        .build()
        );

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);
        requestDTO.setItensChecklist(itensChecklist);

        when(checklistService.createChecklist(any()))
                .thenThrow(new IllegalArgumentException("Tempo total excede o limite permitido"));

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tempo total excede o limite permitido"));
    }

    @Test
    void shouldHandleServiceException() throws Exception {
        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .build();

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);

        when(checklistService.createChecklist(any()))
                .thenThrow(new IllegalArgumentException("Checklist não encontrado"));

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Checklist não encontrado"));
    }

    @Test
    void shouldCreateChecklistSuccessfully() throws Exception {
        LocalTime totalTime = LocalTime.of(1, 0, 0);

        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .totalTime(totalTime)
                .observation("Test observation")
                .build();

        List<ItensChecklistRequestDTO> itensChecklist = List.of(
                ItensChecklistRequestDTO.builder()
                        .postId(1L)
                        .departmentId(1L)
                        .description("Test Item")
                        .position(1L)
                        .activityTime(LocalTime.of(0, 30, 0))
                        .build()
        );

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);
        requestDTO.setItensChecklist(itensChecklist);

        Checklist responseChecklist = Checklist.builder()
                .id(1L)
                .templateName("Template A")
                .totalTime(totalTime)
                .observation("Test observation")
                .build();

        when(checklistService.createChecklist(any(ChecklistRequestDetailsDTO.class)))
                .thenReturn(responseChecklist);

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.templateName").value("Template A"))
                .andExpect(jsonPath("$.status").value(ChecklistAprovStatus.DRAFT.name()))
                .andExpect(jsonPath("$.observation").value("Test observation"));
    }

    @Test
    void shouldReturnBadRequestWhenChecklistIsNull() throws Exception {
        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(null);

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldHandleServiceExceptionWhenCreatingChecklist() throws Exception {
        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .build();

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);

        when(checklistService.createChecklist(any()))
                .thenThrow(new IllegalArgumentException("Template já existente"));

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Template já existente"));
    }

    @Test
    void shouldCreateChecklistWithApprovalFlow() throws Exception {
        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .build();

        ChecklistApprovalDTO approvalDTO = new ChecklistApprovalDTO();
        approvalDTO.setId(1L);

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);
        requestDTO.setChecklistApproval(approvalDTO);

        Checklist responseChecklist = Checklist.builder()
                .id(1L)
                .templateName("Template A")
                .build();

        when(checklistService.createChecklist(any(ChecklistRequestDetailsDTO.class)))
                .thenReturn(responseChecklist);

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.templateName").value("Template A"))
                .andExpect(jsonPath("$.status").value(ChecklistAprovStatus.DRAFT.name()));
    }

    @Test
    void shouldReturnBadRequestWhenInvalidStatus() throws Exception {
        ChecklistRequestDTO checklistRequest = ChecklistRequestDTO.builder()
                .templateName("Template A")
                .build();

        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> requestDTO = new ChecklistRequestDetailsDTO<>();
        requestDTO.setChecklist(checklistRequest);

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    // --- Testes: CommentsItens ---

    @Test
    void shouldAddCommentToChecklistItemSuccessfully() throws Exception {
        CommentsItensRequestDTO requestDTO = new CommentsItensRequestDTO("Novo comentário");
        CommentsItensResponseDTO responseDTO = CommentsItensResponseDTO.builder()
                .id(10L)
                .comment("Novo comentário")
                .createdBy("12345")
                .createdByName("João Silva")
                .build();

        when(checklistService.addCommentToChecklistItem(1L, "Novo comentário")).thenReturn(responseDTO);

        mockMvc.perform(post("/api/checklist/itens/1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\": \"Novo comentário\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.comment").value("Novo comentário"))
                .andExpect(jsonPath("$.createdByName").value("João Silva"));
    }

    @Test
    void shouldReturnBadRequestWhenCommentIsBlank() throws Exception {
        mockMvc.perform(post("/api/checklist/itens/1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldGetCommentsByChecklistItemSuccessfully() throws Exception {
        CommentsItensResponseDTO comment1 = CommentsItensResponseDTO.builder()
                .id(10L)
                .comment("Primeiro comentário")
                .createdBy("12345")
                .createdByName("João Silva")
                .build();
        CommentsItensResponseDTO comment2 = CommentsItensResponseDTO.builder()
                .id(11L)
                .comment("Segundo comentário")
                .createdBy("67890")
                .createdByName("Maria Souza")
                .build();

        when(checklistService.getCommentsByChecklistItem(1L)).thenReturn(List.of(comment1, comment2));

        mockMvc.perform(get("/api/checklist/itens/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].comment").value("Primeiro comentário"))
                .andExpect(jsonPath("$[0].createdByName").value("João Silva"))
                .andExpect(jsonPath("$[1].comment").value("Segundo comentário"))
                .andExpect(jsonPath("$[1].createdByName").value("Maria Souza"));
    }

    @Test
    void shouldReturnEmptyListWhenNoComments() throws Exception {
        when(checklistService.getCommentsByChecklistItem(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/checklist/itens/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldDeleteCommentSuccessfully() throws Exception {
        doNothing().when(checklistService).deleteComment(10L);

        mockMvc.perform(delete("/api/checklist/itens/comments/10"))
                .andExpect(status().isNoContent());
    }
}
