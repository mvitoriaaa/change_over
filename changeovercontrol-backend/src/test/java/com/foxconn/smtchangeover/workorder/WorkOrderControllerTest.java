package com.foxconn.smtchangeover.workorder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxconn.smtchangeover.ChangeDetail;
import com.foxconn.smtchangeover.audit.AuditingDateTimeProvider;
import com.foxconn.smtchangeover.controller.WorkOrderController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderPriorityRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.exceptions.InvalidWorkOrderStateException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.history.WorkOrderHistoryService;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.security.JwtTokenProvider;
import com.foxconn.smtchangeover.service.WorkOrderService;
import org.hibernate.envers.RevisionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkOrderController.class)
@Import(AuditingDateTimeProvider.class)
class WorkOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkOrderService workOrderService;

    @MockitoBean
    private WorkOrderHistoryService workOrderHistoryService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private com.foxconn.smtchangeover.repository.UserRepository userRepository;

    @MockitoBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @MockitoBean
    private List<com.foxconn.smtchangeover.exceptions.strategies.ExceptionHandlerStrategy> exceptionHandlerStrategies;

    @MockitoBean
    private com.foxconn.smtchangeover.exceptions.strategies.DefaultExeptionStrategy defaultExeptionStrategy;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/work-orders";
    private static final String ID = "/{id}";
    private static final String CURRENT_VIEW_TAB = "/current-view-tab";
    private static final String HISTORY_VIEW_TAB = "/history-view-tab";
    private static final String SET_PRIORITY = "/set-priority";
    private static final String CANCEL_WORK_ORDER = "/cancel-work-order";
    private static final String WORK_ORDER_HISTORY = "/work-order-history";
    private static final String GET_PART_NUMBERS = "/get-part-numbers";
    private static final String GET_SMT_LINES = "/get-smt-lines";

    private WorkOrderRequestDTO workOrderRequestDTO;
    private WorkOrder workOrderSalva;
    private WorkOrderPriorityRequestDTO workOrderPriorityRequestDTO;
    private HistoryDTO historyEntry;

    @BeforeEach
    void setUp() {
        workOrderRequestDTO = WorkOrderRequestDTO.builder()
                .externalIdWorkOrder(1L)
                .woSapNumber("WO-00001")
                .woNumber("WO-12345")
                .partNumber("PN-ABCDE")
                .smtLine("SMT-LINE-01")
                .quantity(100)
                .group("GROUP-A")
                .userCreation("test.user")
                .build();

        workOrderSalva = WorkOrder.builder()
                .id(99L)
                .woNumber("WO-12345")
                .build();

        workOrderPriorityRequestDTO = WorkOrderPriorityRequestDTO.builder()
                .id(1L)
                .priority(5)
                .isInCascade(true)
                .build();

        historyEntry = HistoryDTO.builder()
                .revisionNumber(1L)
                .revisionDate(LocalDateTime.now())
                .revisionType(RevisionType.MOD)
                .username("jaire.silva")
                .register("123456")
                .changedFields(new ChangeDetail("EM ANDAMENTO", "CONCLUÍDO"))
                .build();
    }


    @Test
    @DisplayName("Verificar se o contexto da aplicação está sendo carregado")
    void testDeContexto() {
        System.out.println("Contexto de teste carregado com sucesso!");
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request quando campo obrigatório (externalId) for nulo")
    void createWorkOrder_deveRetornarStatusBadRequest_quandoCampoObrigatorioNulo() throws Exception {
        workOrderRequestDTO.setExternalIdWorkOrder(null);

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderRequestDTO)))
                .andExpect(status().isBadRequest());

        verify(workOrderService, never()).createWorkOrder(any(WorkOrderRequestDTO.class), false);
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 201 Created ao criar Work Order com dados válidos")
    void createWorkOrder_deveRetornarStatusCreated_quandoDadosValidos() throws Exception {
        // Arrange
        when(workOrderService.createWorkOrder(any(WorkOrderRequestDTO.class), false)).thenReturn(workOrderSalva);

        // Act & Assert
        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderRequestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(99L))
                .andExpect(jsonPath("$.woNumber").value("WO-12345"));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 409 Conflict ao tentar criar uma Work Order duplicada")
    void createWorkOrder_deveRetornarStatusConflict_quandoWoExistir() throws Exception {
        when(workOrderService.createWorkOrder(any(WorkOrderRequestDTO.class), false))
                .thenThrow(new ResourceAlreadyExistsException("Work Order já existe."));

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderRequestDTO)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized para usuários não autenticados")
    void createWorkOrder_deve_Retornar_Unauthorized_quando_Usuario_Nao_Logado() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderRequestDTO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 500 Internal Server Error quando uma exceção inesperada ocorrer")
    void createWorkOrder_deveRetornarInternalServerError_quandoServicoFalha() throws Exception {
        when(workOrderService.createWorkOrder(any(WorkOrderRequestDTO.class), false))
                .thenThrow(new RuntimeException("Erro inesperado de conexão com o banco"));

        mockMvc.perform(
                        post(BASE_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(workOrderRequestDTO))
                )
                .andExpect(status().isInternalServerError());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 404 Not Found quando tenta pegar uma Work Order que não existe")
    void getWorkOrderById_deve_Retornar_NotFound_quando_WorkOrder_NaoExistir() throws Exception {
        when(workOrderService.getWorkOrderById(any(Long.class))).thenThrow(new ResourceNotFoundException(""));

        mockMvc.perform(
                        get(BASE_URL + ID, Long.MAX_VALUE)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok quando tenta pegar uma Work Order que existe")
    void getWorkOrderById_deve_Retornar_Ok_quando_WorkOrder_Existir() throws Exception {
        when(workOrderService.getWorkOrderById(any(Long.class))).thenReturn(workOrderSalva);

        mockMvc.perform(
                        get(BASE_URL + ID, Long.MAX_VALUE)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok quando tenta pegar a lista paginada de Work Orders para a aba de 'Atuais'")
    void getWorkOrderForCurrentViewTab_deve_Retornar_Ok() throws Exception {
        // ARRANGE
        List<WorkOrder> workOrderList = Collections.singletonList(workOrderSalva);
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> pageDeWorkOrders = new PageImpl<>(workOrderList, pageable, workOrderList.size());

        when(workOrderService.getAllWorkOrdersForCurrentViewTab(any(), any(), any(), any()))
                .thenReturn(pageDeWorkOrders);

        mockMvc.perform(
                        get(BASE_URL + CURRENT_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "2025-09-24T00:00:00")
                                .param("endDate", "2025-09-24T23:59:59")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(workOrderSalva.getId()))
                .andExpect(jsonPath("$.content[0].woNumber").value(workOrderSalva.getWoNumber()));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok com uma página vazia quando nenhum Work Order for encontrado")
    void getWorkOrderForCurrentViewTab_deveRetornarPaginaVazia_quandoNaoHouverResultados() throws Exception {
        // ARRANGE
        // Cria uma página vazia para ser retornada pelo serviço
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> paginaVazia = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(workOrderService.getAllWorkOrdersForCurrentViewTab(any(), any(), any(), any()))
                .thenReturn(paginaVazia);

        mockMvc.perform(
                        get(BASE_URL + CURRENT_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request ao receber um formato de data inválido")
    void getWorkOrderForCurrentViewTab_deveRetornarBadRequest_quandoDataForInvalida() throws Exception {
        // ARRANGE - Nenhum mock de serviço é necessário, pois o erro deve acontecer
        // na camada de conversão de tipos do Spring, antes de chegar ao controller.

        // ACT & ASSERT
        mockMvc.perform(
                        get(BASE_URL + CURRENT_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "DATA_INVALIDA")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar sem autenticação")
    void getWorkOrderForCurrentViewTab_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ARRANGE
        List<WorkOrder> workOrderList = Collections.singletonList(workOrderSalva);
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> pageDeWorkOrders = new PageImpl<>(workOrderList, pageable, workOrderList.size());

        when(workOrderService.getAllWorkOrdersForCurrentViewTab(any(), any(), any(), any()))
                .thenReturn(pageDeWorkOrders);

        mockMvc.perform(
                        get(BASE_URL + CURRENT_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "2025-09-24T00:00:00")
                                .param("endDate", "2025-09-24T23:59:59")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok quando tenta pegar uma lista paginada de Work Orders para a aba de 'Histórico'")
    void getWorkOrderForHistoryViewTab_deve_Retornar_Ok() throws Exception {
        // ARRANGE
        List<WorkOrder> workOrderList = Collections.singletonList(workOrderSalva);
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> pageDeWorkOrders = new PageImpl<>(workOrderList, pageable, workOrderList.size());

        when(workOrderService.getAllWorkOrdersForHistoryViewTab(any(), any(), any(), any()))
                .thenReturn(pageDeWorkOrders);

        mockMvc.perform(
                        get(BASE_URL + HISTORY_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "2025-09-24T00:00:00")
                                .param("endDate", "2025-09-24T23:59:59")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(workOrderSalva.getId()))
                .andExpect(jsonPath("$.content[0].woNumber").value(workOrderSalva.getWoNumber()));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok com uma lista paginada vazia quando nenhum Work Order for encontrada para a aba de 'Histórico'")
    void getWorkOrderForHistoryViewTab_deveRetornarPaginaVazia_quandoNaoHouverResultados() throws Exception {
        // ARRANGE
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> paginaVazia = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(workOrderService.getAllWorkOrdersForHistoryViewTab(any(), any(), any(), any()))
                .thenReturn(paginaVazia);

        mockMvc.perform(
                        get(BASE_URL + HISTORY_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request ao receber um formato de data inválido ao tenta pegar uma lista paginada de Work Orders para a aba de 'Histórico'")
    void getWorkOrderForHistoryViewTab_deveRetornarBadRequest_quandoDataForInvalida() throws Exception {
        // ARRANGE - Nenhum mock de serviço é necessário, pois o erro deve acontecer
        // na camada de conversão de tipos do Spring, antes de chegar ao controller.

        // ACT & ASSERT
        mockMvc.perform(
                        get(BASE_URL + HISTORY_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "DATA_INVALIDA")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar sem autenticação ao tenta pegar uma lista paginada de Work Orders para a aba de 'Histórico'")
    void getWorkOrderForHistoryViewTab_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ARRANGE
        List<WorkOrder> workOrderList = Collections.singletonList(workOrderSalva);
        Pageable pageable = PageRequest.of(0, 10);
        Page<WorkOrder> pageDeWorkOrders = new PageImpl<>(workOrderList, pageable, workOrderList.size());

        when(workOrderService.getAllWorkOrdersForHistoryViewTab(any(), any(), any(), any()))
                .thenReturn(pageDeWorkOrders);

        mockMvc.perform(
                        get(BASE_URL + HISTORY_VIEW_TAB)
                                .with(csrf())
                                .param("page", "0")
                                .param("size", "10")
                                .param("startDate", "2025-09-24T00:00:00")
                                .param("endDate", "2025-09-24T23:59:59")
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok e chamar o serviço em cascata quando os dados forem válidos")
    void setWorkOrderPriority_deveRetornarStatusOk_quandoModoEmCascata() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(1L);
        workOrderPriorityRequestDTO.setIsInCascade(true);

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isOk());

        verify(workOrderService, times(1)).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request quando campo obrigatório (id) for nulo e modo em cascata")
    void setWorkOrderPriority_deveRetornarStatusBadRequest_quandoCampoObrigatorioNulo_e_modo_em_cascata() throws Exception {
        workOrderPriorityRequestDTO.setId(null);
        workOrderPriorityRequestDTO.setIsInCascade(true);
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isBadRequest());

        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 404 Not Found quando o serviço não encontrar o recurso (modo cascata)")
    void setWorkOrderPriority_deveRetornarNotFound_quandoRecursoNaoExiste_e_modoCascata() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(999L);
        workOrderPriorityRequestDTO.setIsInCascade(true);

        doThrow(new ResourceNotFoundException("Work Order não encontrada."))
                .when(workOrderService)
                .setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isNotFound());

        verify(workOrderService, times(1)).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar definir prioridade sem autenticação")
    void setWorkOrderPriority_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(1L);
        workOrderPriorityRequestDTO.setIsInCascade(true);

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isUnauthorized());

        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 Ok e chamar o serviço de troca quando os dados forem válidos")
    void setWorkOrderPriority_deveRetornarStatusOk_quandoModoTrocado() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(1L);
        workOrderPriorityRequestDTO.setIsInCascade(false);

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isOk());

        verify(workOrderService, times(1)).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request quando campo obrigatório (id) for nulo e modo em switched")
    void setWorkOrderPriority_deveRetornarStatusBadRequest_quando_Campo_Obrigatorio_Nulo_e_modo_swithced() throws Exception {
        workOrderPriorityRequestDTO.setId(null);
        workOrderPriorityRequestDTO.setIsInCascade(false);
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isBadRequest());

        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 404 Not Found quando o serviço não encontrar o recurso (modo switched)")
    void setWorkOrderPriority_deveRetornarNotFound_quandoRecursoNaoExiste_e_modo_switched() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(999L);
        workOrderPriorityRequestDTO.setIsInCascade(false);

        doThrow(new ResourceNotFoundException("Work Order não encontrada."))
                .when(workOrderService)
                .setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isNotFound());

        verify(workOrderService, times(1)).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar definir prioridade sem autenticação")
    void setWorkOrderPriority_deve_Retornar_Unauthorized_quando_Nao_Autenticado_e_modo_switched() throws Exception {
        // ARRANGE
        workOrderPriorityRequestDTO.setId(1L);
        workOrderPriorityRequestDTO.setIsInCascade(false);

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + SET_PRIORITY)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workOrderPriorityRequestDTO)))
                .andExpect(status().isUnauthorized());

        verify(workOrderService, never()).setWorkOrderPrioritySwitched(any(WorkOrderPriorityRequestDTO.class));
        verify(workOrderService, never()).setWorkOrderPriorityInCascade(any(WorkOrderPriorityRequestDTO.class));
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar cancelar Work Order sem autenticação")
    void cancelWorkOrder_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        mockMvc.perform(
                        post(BASE_URL + CANCEL_WORK_ORDER + ID, Long.MAX_VALUE)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());

        verify(workOrderService, never()).cancelWorkOrder(any(Long.class));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK e a mensagem de sucesso ao cancelar uma Work Order")
    void cancelWorkOrder_deveRetornarOk_quandoUsuarioAutenticado() throws Exception {
        doNothing().when(workOrderService).cancelWorkOrder(any(Long.class));

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + CANCEL_WORK_ORDER + ID, Long.MAX_VALUE)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Work Order canceled"));

        verify(workOrderService, times(1)).cancelWorkOrder(Long.MAX_VALUE);
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 404 Not Found ao tentar cancelar uma Work Order inexistente")
    void cancelWorkOrder_deveRetornarNotFound_quandoWoNaoExistir() throws Exception {
        doThrow(new ResourceNotFoundException("A work order with this ID or number doesn't exist."))
                .when(workOrderService)
                .cancelWorkOrder(any(Long.class));

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + CANCEL_WORK_ORDER + ID, Long.MAX_VALUE)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        // VERIFY
        verify(workOrderService, times(1)).cancelWorkOrder(Long.MAX_VALUE);
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 409 Conflict se a Work Order não puder ser cancelada (ex: já concluída)")
    void cancelWorkOrder_deveRetornarConflict_quandoRegraDeNegocioImpede() throws Exception {
        // ARRANGE
        long workOrderId = 2L;
        String mensagemErro = "A Ordem de Serviço já foi concluída e não pode ser cancelada.";

        doThrow(new InvalidWorkOrderStateException(mensagemErro))
                .when(workOrderService)
                .cancelWorkOrder(workOrderId);

        // ACT & ASSERT
        mockMvc.perform(post(BASE_URL + CANCEL_WORK_ORDER + ID, workOrderId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(mensagemErro));

        // VERIFY
        verify(workOrderService, times(1)).cancelWorkOrder(workOrderId);
    }

    /*-------------------------------------------------------------------------------------------------------------------*/
    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com a página de histórico detalhada de uma Work Order")
    void getWorkOrderHistory_deveRetornarPaginaDeHistorico_quandoWoExistir() throws Exception {
        // ARRANGE
        long workOrderId = 1L;
        Pageable pageable = PageRequest.of(0, 10);

        List<HistoryDTO> historyList = Collections.singletonList(historyEntry);
        Page<HistoryDTO> historyPage = new PageImpl<>(historyList, pageable, 1);

        when(workOrderHistoryService.getWorkOrderHistory(workOrderId, null, null, pageable)).thenReturn(historyPage);

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, workOrderId)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(historyEntry.getRevisionNumber()))
                .andExpect(jsonPath("$.content[0].revisionType").value(RevisionType.MOD.toString()))
                .andExpect(jsonPath("$.content[0].user").value(historyEntry.getUsername()))
                .andExpect(jsonPath("$.content[0].matricula").value(historyEntry.getRegister()))
                .andExpect(jsonPath("$.content[0].changedFields.now").value("CONCLUÍDO"));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK filtrando histórico por intervalo de datas")
    void getWorkOrderHistory_deveRetornarPaginaFiltrada_quandoDatasForemValidas() throws Exception {
        // ARRANGE
        long workOrderId = 1L;
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 5, 28);
        Pageable pageable = PageRequest.of(0, 10);

        List<HistoryDTO> historyList = Collections.singletonList(historyEntry);
        Page<HistoryDTO> historyPage = new PageImpl<>(historyList, pageable, 1);

        when(workOrderHistoryService.getWorkOrderHistory(workOrderId, start, end, pageable)).thenReturn(historyPage);

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, workOrderId)
                        .param("page", "0")
                        .param("size", "10")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-05-28")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 400 Bad Request ao receber formato de data inválido no filtro de histórico")
    void getWorkOrderHistory_deveRetornarBadRequest_quandoDataForInvalida() throws Exception {
        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, 1L)
                        .param("page", "0")
                        .param("size", "10")
                        .param("startDate", "DATA_INVALIDA")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com uma página vazia se a Work Order não tiver histórico")
    void getWorkOrderHistory_deveRetornarPaginaVazia_quandoNaoHouverHistorico() throws Exception {
        // ARRANGE
        long workOrderId = 2L;
        Pageable pageable = PageRequest.of(0, 10);

        Page<HistoryDTO> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(workOrderHistoryService.getWorkOrderHistory(workOrderId, null, null, pageable)).thenReturn(emptyPage);

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, workOrderId)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 404 Not Found ao solicitar histórico de uma Work Order inexistente")
    void getWorkOrderHistory_deveRetornarNotFound_quandoWoNaoExistir() throws Exception {
        // ARRANGE
        long idInexistente = 999L;
        Pageable pageable = PageRequest.of(0, 10);

        when(workOrderHistoryService.getWorkOrderHistory(idInexistente, null, null, pageable))
                .thenThrow(new ResourceNotFoundException("Work Order não encontrada."));

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, idInexistente)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar o histórico sem autenticação")
    void getWorkOrderHistory_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + WORK_ORDER_HISTORY + ID, 1L)
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(workOrderHistoryService, never()).getWorkOrderHistory(any(Long.class), any(), any(), any(Pageable.class));
    }

    /*-------------------------------------------------------------------------------------------------------------------*/

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com a lista de Part Numbers disponíveis")
    void getAllPartNumbers_deveRetornarListaDePartNumbers_quandoExistirem() throws Exception {
        // ARRANGE
        List<PartNumberDTO> partNumberList = Arrays.asList(
                new PartNumberDTO("PN-ABC-123"),
                new PartNumberDTO("PN-DEF-456")
        );

        when(workOrderService.getAvailablePartNumbers()).thenReturn(partNumberList);

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_PART_NUMBERS)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].partNumber").value("PN-ABC-123"))
                .andExpect(jsonPath("$[1].partNumber").value("PN-DEF-456"));

        // VERIFY
        verify(workOrderService, times(1)).getAvailablePartNumbers();
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com uma lista vazia quando não houver Part Numbers")
    void getAllPartNumbers_deveRetornarListaVazia_quandoNaoExistirem() throws Exception {
        // ARRANGE
        when(workOrderService.getAvailablePartNumbers()).thenReturn(Collections.emptyList());

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_PART_NUMBERS)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        // VERIFY
        verify(workOrderService, times(1)).getAvailablePartNumbers();
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 500 Internal Server Error quando o serviço lançar uma exceção")
    void getAllPartNumbers_deveRetornar500_quandoServicoFalhar() throws Exception {
        // ARRANGE
        // Configura o mock para lançar uma exceção genérica
        when(workOrderService.getAvailablePartNumbers()).thenThrow(new RuntimeException("Erro de banco de dados"));

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_PART_NUMBERS)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        // VERIFY
        verify(workOrderService, times(1)).getAvailablePartNumbers();
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar sem autenticação")
    void getAllPartNumbers_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_PART_NUMBERS)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // VERIFY
        verify(workOrderService, never()).getAvailablePartNumbers();
    }

    /*-------------------------------------------------------------------------------------------------------------------*/

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com a lista de SMT Lines disponíveis")
    void getAllSmtLines_deveRetornarListaDeSmtLines_quandoExistirem() throws Exception {
        // ARRANGE
        List<SmtLineDTO> smtLineList = Arrays.asList(
                new SmtLineDTO("SMT-LINE-01"),
                new SmtLineDTO("SMT-LINE-02")
        );

        when(workOrderService.getAvailableSmtLines()).thenReturn(smtLineList);

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_SMT_LINES)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].smtLine").value("SMT-LINE-01"))
                .andExpect(jsonPath("$[1].smtLine").value("SMT-LINE-02"));

        // VERIFY
        verify(workOrderService, times(1)).getAvailableSmtLines();
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 200 OK com uma lista vazia quando não houver SMT Lines")
    void getAllSmtLines_deveRetornarListaVazia_quandoNaoExistirem() throws Exception {
        // ARRANGE
        when(workOrderService.getAvailableSmtLines()).thenReturn(Collections.emptyList());

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_SMT_LINES)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        // VERIFY
        verify(workOrderService, times(1)).getAvailableSmtLines();
    }

    @Test
    @WithMockUser
    @DisplayName("Deve retornar 500 Internal Server Error quando o serviço lançar uma exceção")
    void getAllSmtLines_deveRetornar500_quandoServicoFalhar() throws Exception {
        // ARRANGE
        when(workOrderService.getAvailableSmtLines()).thenThrow(new RuntimeException("Falha na comunicação com o sistema legado."));

        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_SMT_LINES)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());

        // VERIFY
        verify(workOrderService, times(1)).getAvailableSmtLines();
    }

    @Test
    @DisplayName("Deve retornar 401 Unauthorized ao tentar acessar sem autenticação")
    void getAllSmtLines_deveRetornarUnauthorized_quandoNaoAutenticado() throws Exception {
        // ACT & ASSERT
        mockMvc.perform(get(BASE_URL + GET_SMT_LINES)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        // VERIFY
        verify(workOrderService, never()).getAvailableSmtLines();
    }
}