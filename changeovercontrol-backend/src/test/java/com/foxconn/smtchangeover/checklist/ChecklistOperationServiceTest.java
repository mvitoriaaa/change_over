package com.foxconn.smtchangeover.checklist;

import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistResponseDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResumeResponseDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import com.foxconn.smtchangeover.mapper.ChecklistOperationMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.service.ChecklistOperationService;
import com.foxconn.smtchangeover.service.WorkOrderLocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChecklistOperationServiceTest {

    @Mock
    private ChecklistOperationRepository checklistOperationRepository;

    @Mock
    private ChecklistOperationMapper mapper;

    @Mock
    private WorkOrderLocationService workOrderLocationService;

    @InjectMocks
    private ChecklistOperationService checklistOperationService;

    private ChecklistOperation mockChecklistOperation;
    private ChecklistOperationResponseDTO mockResponseDTO;
    private WorkOrder mockWorkOrder;
    private Checklist mockChecklist;

    @BeforeEach
    void setUp() {
        // Setup mock WorkOrder
        mockWorkOrder = WorkOrder.builder()
                .id(1L)
                .woNumber("WO-001")
                .partNumber("PN-12345")
                .smtLine("SMT-LINE-01")
                .build();

        // Setup mock Checklist
        mockChecklist = Checklist.builder()
                .id(1L)
                .templateName("Checklist Padrão")
                .checklistItens(new ArrayList<>())
                .build();

        // Setup mock ChecklistOperation
        mockChecklistOperation = new ChecklistOperation();
        mockChecklistOperation.setId(1L);
        mockChecklistOperation.setWorkOrder(mockWorkOrder);
        mockChecklistOperation.setChecklist(mockChecklist);
        mockChecklistOperation.setStartTime(LocalDateTime.of(2026, 3, 19, 23, 0));
        mockChecklistOperation.setEndTime(LocalDateTime.of(2026, 3, 20, 2, 57));
        mockChecklistOperation.setStatus(CheckListOperationStatus.FINISHED);
        mockChecklistOperation.setResults(new ArrayList<>());

        // Setup mock DTO
        WorkOrderResumeResponseDTO workOrderDTO = WorkOrderResumeResponseDTO.builder()
                .id(1L)
                .woNumber("WO-001")
                .partNumber("PN-12345")
                .smtLine("SMT-LINE-01")
                .build();

        ChecklistResponseDTO checklistDTO = ChecklistResponseDTO.builder()
                .id(1L)
                .templateName("Checklist Padrão")
                .build();

        mockResponseDTO = ChecklistOperationResponseDTO.builder()
                .id(1L)
                .workOrder(workOrderDTO)
                .checklist(checklistDTO)
                .startTime(LocalDateTime.of(2026, 3, 19, 23, 0))
                .endTime(LocalDateTime.of(2026, 3, 20, 2, 57))
                .status("FINISHED")
                .totalItems(10)
                .completedItems(10)
                .step(new ArrayList<>(List.of("Início das Atividades")))
                .currentLocation("ASSEMBLY")
                .build();
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve retornar página de operações finalizadas")
    void getAllChecklistOperationForHistoryTab_deveRetornarPaginaComSucesso() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                List.of("PN-12345"),
                List.of("SMT-LINE-01"),
                null
        );
        LocalDateTime startDate = LocalDateTime.of(2026, 3, 1, 0, 0);
        LocalDateTime endDate = LocalDateTime.of(2026, 3, 31, 23, 59);
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Collections.singletonList(mockChecklistOperation),
                pageable,
                1
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("ASSEMBLY");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, startDate, endDate, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(1L);
        assertThat(result.getContent().get(0).getStatus()).isEqualTo("FINISHED");
        assertThat(result.getContent().get(0).getCurrentLocation()).isEqualTo("ASSEMBLY");

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
        verify(mapper, times(1)).toResponseDTO(mockChecklistOperation);
        verify(workOrderLocationService, times(1)).currentLocationWorkOrder(1L);
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve retornar página vazia quando não houver operações")
    void getAllChecklistOperationForHistoryTab_deveRetornarPaginaVazia() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, null
        );
        LocalDateTime startDate = LocalDateTime.of(2026, 3, 1, 0, 0);
        LocalDateTime endDate = LocalDateTime.of(2026, 3, 31, 23, 59);
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(emptyPage);

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, startDate, endDate, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
        verify(mapper, never()).toResponseDTO(any());
        verify(workOrderLocationService, never()).currentLocationWorkOrder(any());
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve aplicar filtros de partNumbers")
    void getAllChecklistOperationForHistoryTab_deveAplicarFiltrosPartNumbers() {
        // Arrange
        List<String> partNumbers = Arrays.asList("PN-12345", "PN-67890");
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                partNumbers, null, null
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Collections.singletonList(mockChecklistOperation),
                pageable,
                1
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("ASSEMBLY");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, null, null, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getWorkOrder().getPartNumber()).isEqualTo("PN-12345");

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve aplicar filtros de smtLines")
    void getAllChecklistOperationForHistoryTab_deveAplicarFiltrosSmtLines() {
        // Arrange
        List<String> smtLines = Arrays.asList("SMT-LINE-01", "SMT-LINE-02");
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, smtLines, null
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Collections.singletonList(mockChecklistOperation),
                pageable,
                1
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("ASSEMBLY");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, null, null, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getWorkOrder().getSmtLine()).isEqualTo("SMT-LINE-01");

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve aplicar filtro de keyword")
    void getAllChecklistOperationForHistoryTab_deveAplicarFiltroKeyword() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, "WO-001"
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Collections.singletonList(mockChecklistOperation),
                pageable,
                1
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("ASSEMBLY");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, null, null, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getWorkOrder().getWoNumber()).isEqualTo("WO-001");

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve enriquecer DTO com localização atual")
    void getAllChecklistOperationForHistoryTab_deveEnriquecerDTOComLocalizacao() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, null
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Collections.singletonList(mockChecklistOperation),
                pageable,
                1
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("FEEDER_LIST");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, null, null, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent().get(0).getCurrentLocation()).isEqualTo("FEEDER_LIST");

        verify(workOrderLocationService, times(1)).currentLocationWorkOrder(1L);
    }

    @Test
    @DisplayName("getAllChecklistOperationForHistoryTab - Deve processar múltiplas operações")
    void getAllChecklistOperationForHistoryTab_deveProcessarMultiplasOperacoes() {
        // Arrange
        ChecklistOperation operation2 = new ChecklistOperation();
        operation2.setId(2L);
        operation2.setWorkOrder(mockWorkOrder);
        operation2.setChecklist(mockChecklist);
        operation2.setEndTime(LocalDateTime.of(2026, 3, 19, 1, 30));
        operation2.setStatus(CheckListOperationStatus.FINISHED);
        operation2.setResults(new ArrayList<>());

        ChecklistOperationResponseDTO responseDTO2 = ChecklistOperationResponseDTO.builder()
                .id(2L)
                .status("FINISHED")
                .currentLocation("ASSEMBLY")
                .build();

        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, null
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "endTime"));

        Page<ChecklistOperation> mockPage = new PageImpl<>(
                Arrays.asList(mockChecklistOperation, operation2),
                pageable,
                2
        );

        when(checklistOperationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(mapper.toResponseDTO(mockChecklistOperation)).thenReturn(mockResponseDTO);
        when(mapper.toResponseDTO(operation2)).thenReturn(responseDTO2);
        when(workOrderLocationService.currentLocationWorkOrder(1L)).thenReturn("ASSEMBLY");

        // Act
        Page<ChecklistOperationResponseDTO> result = checklistOperationService
                .getAllChecklistOperationForHistoryTab(filters, null, null, pageable);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);

        verify(checklistOperationRepository, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
        verify(mapper, times(2)).toResponseDTO(any(ChecklistOperation.class));
        verify(workOrderLocationService, times(2)).currentLocationWorkOrder(1L);
    }
}
