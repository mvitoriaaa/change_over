package com.foxconn.smtchangeover.workorder;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderPriorityRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderCreatedEvent;
import com.foxconn.smtchangeover.exceptions.InvalidWorkOrderStateException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import com.foxconn.smtchangeover.service.ChecklistOperationService;
import com.foxconn.smtchangeover.service.RecentlyCanceledWoService;
import com.foxconn.smtchangeover.service.WorkOrderService;
import org.hibernate.envers.RevisionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WorkOrderServiceTest {
    @Mock
    private WorkOrderRepository workOrderRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private RecentlyCanceledWoService recentlyCanceledWoService;

    @Mock
    private ChecklistOperationService checklistOperationService;

    @InjectMocks
    private WorkOrderService workOrderService;

    private WorkOrder workOrder, wo1, wo2, wo3;
    private WorkOrderRequestDTO workOrderRequestDTO;
    private WorkOrderPriorityRequestDTO workOrderPriorityRequestDTO;
    private HistoryDTO historyEntry;
    private ChecklistOperation checklistOperation;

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
                .build();

        workOrder = workOrderRequestDTO.toEntity();
        workOrder.setId(1L);

        // Mock do ChecklistOperation
        checklistOperation = ChecklistOperation.builder()
                .id(1L)
                .workOrder(workOrder)
                .build();

        wo1 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(10L)
                .woSapNumber("WO-SAP-101")
                .woNumber("WO-101")
                .partNumber("PN-ABC")
                .smtLine("LINE-01")
                .group("GROUP-A")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now().minusDays(1))
                .finalizedAt(LocalDateTime.now().plusDays(1))
                .build();

        wo2 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(11L)
                .woSapNumber("WO-SAP-102")
                .woNumber("WO-102")
                .partNumber("PN-DEF")
                .smtLine("LINE-3")
                .group("GROUP-B")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now().minusDays(2))
                .finalizedAt(LocalDateTime.now().plusDays(2))
                .build();

        wo3 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(12L)
                .woSapNumber("WO-SAP-103")
                .woNumber("WO-103")
                .partNumber("PN-ABC")
                .smtLine("LINE-01")
                .group("GROUP-C")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now())
                .finalizedAt(LocalDateTime.now())
                .build();
    }


    @Test
    @DisplayName("Verificar se o contexto da aplicação está sendo carregado")
    void testDeContexto() {
        System.out.println("Contexto de teste carregado com sucesso!");
    }

    // ===== TESTES PARA createWorkOrder =====

//    @Test
//    @DisplayName("Deve criar uma Work Order com sucesso quando ela não existir")
//    void createWorkOrder_deveCriarComSucesso_quandoNaoExistir() {
//        // ARRANGE
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(any(Long.class), any(String.class))).thenReturn(false);
//        when(workOrderRepository.save(any(WorkOrder.class))).thenReturn(workOrder);
//        when(checklistOperationService.createChecklistOperationByWorkOrder(any(WorkOrder.class))).thenReturn(checklistOperation);
//
//        // ACT
//        WorkOrder result = workOrderService.createWorkOrder(workOrderRequestDTO);
//
//        // ASSERT
//        assertThat(result).isNotNull();
//        assertThat(result.getExternalIdWorkOrder()).isEqualTo(workOrder.getExternalIdWorkOrder());
//        assertThat(result.getWoNumber()).isEqualTo(workOrder.getWoNumber());
//        assertThat(result.getPartNumber()).isEqualTo(workOrder.getPartNumber());
//        assertThat(result.getSmtLine()).isEqualTo(workOrder.getSmtLine());
//        assertThat(result.getQuantity()).isEqualTo(workOrder.getQuantity());
//
//        // VERIFY: Garante que os métodos corretos foram chamados na ordem certa
//        verify(workOrderRepository, times(1)).existsByExternalIdWorkOrderOrWoNumber(
//                workOrderRequestDTO.getExternalIdWorkOrder(),
//                workOrderRequestDTO.getWoNumber()
//        );
//        verify(workOrderRepository, times(1)).save(any(WorkOrder.class));
//        verify(checklistOperationService, times(1)).createChecklistOperationByWorkOrder(any(WorkOrder.class));
//        verify(eventPublisher, times(1)).publishEvent(any(WorkOrderCreatedEvent.class));
//    }

//    @Test
//    @DisplayName("Deve lançar ResourceAlreadyExistsException ao tentar criar uma Work Order duplicada por externalId")
//    void createWorkOrder_deveLancarExcecao_quandoExternalIdJaExistir() {
//        // ARRANGE
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(
//                workOrderRequestDTO.getExternalIdWorkOrder(),
//                workOrderRequestDTO.getWoNumber()
//        )).thenReturn(true);
//
//        // ACT & ASSERT
//        ResourceAlreadyExistsException exception = assertThrows(ResourceAlreadyExistsException.class, () -> {
//            workOrderService.createWorkOrder(workOrderRequestDTO);
//        });
//
//        assertThat(exception.getMessage()).isEqualTo("A work order with the same ExternalId e/ou Number already exists.");
//
//        // VERIFY: Garante que nada foi salvo ou publicado
//        verify(workOrderRepository, times(1)).existsByExternalIdWorkOrderOrWoNumber(any(), any());
//        verify(workOrderRepository, never()).save(any(WorkOrder.class));
//        verify(checklistOperationService, never()).createChecklistOperationByWorkOrder(any(WorkOrder.class));
//        verify(eventPublisher, never()).publishEvent(any(WorkOrderCreatedEvent.class));
//    }

//    @Test
//    @DisplayName("Deve lançar ResourceAlreadyExistsException ao tentar criar uma Work Order duplicada por woNumber")
//    void createWorkOrder_deveLancarExcecao_quandoWoNumberJaExistir() {
//        // ARRANGE
//        WorkOrderRequestDTO requestWithDuplicateNumber = WorkOrderRequestDTO.builder()
//                .externalIdWorkOrder(999L) // ID diferente
//                .woNumber("WO-12345") // Mesmo número
//                .partNumber("PN-DIFFERENT")
//                .smtLine("SMT-LINE-02")
//                .quantity(200)
//                .group("GROUP-B")
//                .userCreation("another.user")
//                .build();
//
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(999L, "WO-12345")).thenReturn(true);
//
//        // ACT & ASSERT
//        ResourceAlreadyExistsException exception = assertThrows(ResourceAlreadyExistsException.class, () -> {
//            workOrderService.createWorkOrder(requestWithDuplicateNumber);
//        });
//
//        assertThat(exception.getMessage()).isEqualTo("A work order with the same ExternalId e/ou Number already exists.");
//
//        // VERIFY
//        verify(workOrderRepository, times(1)).existsByExternalIdWorkOrderOrWoNumber(999L, "WO-12345");
//        verify(workOrderRepository, never()).save(any(WorkOrder.class));
//        verify(checklistOperationService, never()).createChecklistOperationByWorkOrder(any(WorkOrder.class));
//        verify(eventPublisher, never()).publishEvent(any(WorkOrderCreatedEvent.class));
//    }
//
//    @Test
//    @DisplayName("Deve criar Work Order mesmo com externalIdWorkOrder nulo")
//    void createWorkOrder_deveCriarComSucesso_quandoExternalIdForNulo() {
//        // ARRANGE
//        WorkOrderRequestDTO requestWithNullExternalId = WorkOrderRequestDTO.builder()
//                .externalIdWorkOrder(null) // ID nulo
//                .woSapNumber("WO-00002")
//                .woNumber("WO-67890")
//                .partNumber("PN-FGHIJ")
//                .smtLine("SMT-LINE-02")
//                .quantity(150)
//                .group("GROUP-B")
//                .userCreation("test.user2")
//                .build();
//
//        WorkOrder expectedWorkOrder = requestWithNullExternalId.toEntity();
//        expectedWorkOrder.setId(2L);
//
//        // Como externalId é null, o método não deve chamar existsByExternalIdWorkOrderOrWoNumber
//        when(workOrderRepository.save(any(WorkOrder.class))).thenReturn(expectedWorkOrder);
//        when(checklistOperationService.createChecklistOperationByWorkOrder(any(WorkOrder.class))).thenReturn(checklistOperation);
//
//        // ACT
//        WorkOrder result = workOrderService.createWorkOrder(requestWithNullExternalId);
//
//        // ASSERT
//        assertThat(result).isNotNull();
//        assertThat(result.getExternalIdWorkOrder()).isNull();
//        assertThat(result.getWoNumber()).isEqualTo("WO-67890");
//
//        // VERIFY: Como externalId é null, não deve verificar duplicatas
//        verify(workOrderRepository, never()).existsByExternalIdWorkOrderOrWoNumber(any(), any());
//        verify(workOrderRepository, times(1)).save(any(WorkOrder.class));
//        verify(checklistOperationService, times(1)).createChecklistOperationByWorkOrder(any(WorkOrder.class));
//        verify(eventPublisher, times(1)).publishEvent(any(WorkOrderCreatedEvent.class));
//    }
//
//    @Test
//    @DisplayName("Deve lançar InvalidWorkOrderStateException quando checklistOperation for null")
//    void createWorkOrder_deveLancarExcecao_quandoChecklistOperationForNull() {
//        // ARRANGE
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(any(), any())).thenReturn(false);
//        when(workOrderRepository.save(any(WorkOrder.class))).thenReturn(workOrder);
//        when(checklistOperationService.createChecklistOperationByWorkOrder(any(WorkOrder.class))).thenReturn(null); // Retorna null
//
//        // ACT & ASSERT
//        InvalidWorkOrderStateException exception = assertThrows(InvalidWorkOrderStateException.class, () -> {
//            workOrderService.createWorkOrder(workOrderRequestDTO);
//        });
//
//        assertThat(exception.getMessage()).isEqualTo("Checklist operation cannot be null.");
//
//        // VERIFY: Work Order foi salva, mas o evento não deve ser publicado
//        verify(workOrderRepository, times(1)).existsByExternalIdWorkOrderOrWoNumber(any(), any());
//        verify(workOrderRepository, times(1)).save(any(WorkOrder.class));
//        verify(checklistOperationService, times(1)).createChecklistOperationByWorkOrder(any(WorkOrder.class));
//        verify(eventPublisher, never()).publishEvent(any(WorkOrderCreatedEvent.class));
//    }
//
//    @Test
//    @DisplayName("Deve capturar ArgumentCaptor e verificar os dados da Work Order salva")
//    void createWorkOrder_deveVerificarDadosSalvos_comArgumentCaptor() {
//        // ARRANGE
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(any(), any())).thenReturn(false);
//        when(workOrderRepository.save(any(WorkOrder.class))).thenReturn(workOrder);
//        when(checklistOperationService.createChecklistOperationByWorkOrder(any(WorkOrder.class))).thenReturn(checklistOperation);
//
//        // ACT
//        WorkOrder result = workOrderService.createWorkOrder(workOrderRequestDTO);
//
//        // ASSERT & VERIFY usando ArgumentCaptor
//        ArgumentCaptor<WorkOrder> workOrderCaptor = ArgumentCaptor.forClass(WorkOrder.class);
//        verify(workOrderRepository, times(1)).save(workOrderCaptor.capture());
//
//        WorkOrder savedWorkOrder = workOrderCaptor.getValue();
//        assertThat(savedWorkOrder.getExternalIdWorkOrder()).isEqualTo(1L);
//        assertThat(savedWorkOrder.getWoSapNumber()).isEqualTo("WO-00001");
//        assertThat(savedWorkOrder.getWoNumber()).isEqualTo("WO-12345");
//        assertThat(savedWorkOrder.getPartNumber()).isEqualTo("PN-ABCDE");
//        assertThat(savedWorkOrder.getSmtLine()).isEqualTo("SMT-LINE-01");
//        assertThat(savedWorkOrder.getQuantity()).isEqualTo(100);
//        assertThat(savedWorkOrder.getGroup()).isEqualTo("GROUP-A");
//        assertThat(savedWorkOrder.getUserCreation()).isEqualTo("test.user");
//
//        // Verify event publication with ArgumentCaptor
//        ArgumentCaptor<WorkOrderCreatedEvent> eventCaptor = ArgumentCaptor.forClass(WorkOrderCreatedEvent.class);
//        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
//
//        WorkOrderCreatedEvent publishedEvent = eventCaptor.getValue();
//        // Para records, use o método sem prefixo "get"
//        assertThat(publishedEvent.workOrder()).isEqualTo(result);
//    }

//    @Test
//    @DisplayName("Deve processar corretamente todos os campos do WorkOrderRequestDTO")
//    void createWorkOrder_deveProcessarTodosCampos_corretamente() {
//        // ARRANGE
//        WorkOrderRequestDTO completeRequest = WorkOrderRequestDTO.builder()
//                .externalIdWorkOrder(555L)
//                .woSapNumber("WO-SAP-555")
//                .woNumber("WO-COMPLETE-555")
//                .partNumber("PN-COMPLETE")
//                .smtLine("SMT-COMPLETE-LINE")
//                .quantity(999)
//                .group("COMPLETE-GROUP")
//                .userCreation("complete.user")
//                .build();
//
//        WorkOrder expectedResult = completeRequest.toEntity();
//        expectedResult.setId(555L);
//
//        when(workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(555L, "WO-COMPLETE-555")).thenReturn(false);
//        when(workOrderRepository.save(any(WorkOrder.class))).thenReturn(expectedResult);
//        when(checklistOperationService.createChecklistOperationByWorkOrder(any(WorkOrder.class))).thenReturn(checklistOperation);
//
//        // ACT
//        WorkOrder result = workOrderService.createWorkOrder(completeRequest);
//
//        // ASSERT
//        assertThat(result).isNotNull();
//        assertThat(result.getExternalIdWorkOrder()).isEqualTo(555L);
//        assertThat(result.getWoSapNumber()).isEqualTo("WO-SAP-555");
//        assertThat(result.getWoNumber()).isEqualTo("WO-COMPLETE-555");
//        assertThat(result.getPartNumber()).isEqualTo("PN-COMPLETE");
//        assertThat(result.getSmtLine()).isEqualTo("SMT-COMPLETE-LINE");
//        assertThat(result.getQuantity()).isEqualTo(999);
//        assertThat(result.getGroup()).isEqualTo("COMPLETE-GROUP");
//        assertThat(result.getUserCreation()).isEqualTo("complete.user");
//
//        // VERIFY
//        verify(workOrderRepository, times(1)).existsByExternalIdWorkOrderOrWoNumber(555L, "WO-COMPLETE-555");
//        verify(workOrderRepository, times(1)).save(any(WorkOrder.class));
//        verify(checklistOperationService, times(1)).createChecklistOperationByWorkOrder(expectedResult);
//        verify(eventPublisher, times(1)).publishEvent(any(WorkOrderCreatedEvent.class));
//    }

    // ===== TESTES EXISTENTES PARA OUTROS MÉTODOS =====

    @Test
    @DisplayName("Deve cancelar uma Work Order com sucesso quando o status permitir")
    void cancelWorkOrder_deveCancelarComSucesso() {
        // ARRANGE
        long workOrderId = 2L;
        workOrder.setId(workOrderId);
        workOrder.setStatus(Status.IN_PROGRESS);

        when(workOrderRepository.findById(workOrderId)).thenReturn(Optional.of(workOrder));

        // ACT
        workOrderService.cancelWorkOrder(workOrderId);

        // ASSERT & VERIFY
        ArgumentCaptor<WorkOrder> workOrderCaptor = ArgumentCaptor.forClass(WorkOrder.class);
        verify(workOrderRepository, times(1)).save(workOrderCaptor.capture());

        WorkOrder savedWorkOrder = workOrderCaptor.getValue();
        assertThat(savedWorkOrder.getStatus()).isEqualTo(Status.CANCELLED);

        verify(recentlyCanceledWoService, times(1)).recordCancellation(savedWorkOrder);
    }

    @Test
    @DisplayName("Deve lançar InvalidWorkOrderStateException ao tentar cancelar uma WO já cancelada")
    void cancelWorkOrder_deveLancarExcecao_quandoJaCancelada() {
        // ARRANGE
        long workOrderId = 1L;
        workOrder.setId(workOrderId);
        workOrder.setStatus(Status.CANCELLED);
        when(workOrderRepository.findById(workOrderId)).thenReturn(Optional.of(workOrder));

        // ACT & ASSERT
        assertThrows(InvalidWorkOrderStateException.class, () -> {
            workOrderService.cancelWorkOrder(workOrderId);
        });

        // VERIFY
        verify(workOrderRepository, never()).save(any());
        verify(recentlyCanceledWoService, never()).recordCancellation(any());
    }

    @Test
    @DisplayName("Deve chamar o repositório com a Specification e Pageable corretos e retornar a página de Work Orders")
    void getAllWorkOrdersForCurrentViewTab_deveRetornarPaginaDeWorkOrders() {
        // ARRANGE
        // 1. Crie os dados de entrada para o método do serviço
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();
        filters.add("statuses", "OPENED");
        LocalDateTime startDate = LocalDateTime.now().minusDays(5);
        LocalDateTime endDate = LocalDateTime.now();
        Pageable pageableIn = PageRequest.of(0, 20, Sort.by("openedAt").descending());

        wo1.setId(1L);
        wo2.setId(2L);
        wo3.setId(3L);

        List<WorkOrder> workOrderList = Arrays.asList(wo1, wo2, wo3);

        Page<WorkOrder> expectedPage = new PageImpl<>(workOrderList, pageableIn, 1);

        when(workOrderRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(expectedPage);

        // ACT
        Page<WorkOrder> actualPage = workOrderService.getAllWorkOrdersForCurrentViewTab(
                filters,
                startDate,
                endDate,
                pageableIn
        );

        // ASSERT
        assertThat(actualPage).isNotNull();
        assertThat(actualPage.getTotalElements()).isEqualTo(3);
        assertThat(actualPage.getContent()).containsExactly(wo1, wo2, wo3);
        assertThat(actualPage).isEqualTo(expectedPage);
        verify(workOrderRepository, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }
}