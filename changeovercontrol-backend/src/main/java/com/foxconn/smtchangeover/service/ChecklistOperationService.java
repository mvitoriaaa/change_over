package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.checklist.AutoScaleParticipantDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationStartDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.DepartmentSummaryDTO;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.enums.ChecklistOperationType;
import com.foxconn.smtchangeover.repository.ChecklistAlertQueueRepository;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationStartEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderStatusUpdatedEvent;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import com.foxconn.smtchangeover.filterTerms.ChecklistOperationNextTabFilterTerms;
import com.foxconn.smtchangeover.mapper.ChecklistOperationMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.ChecklistOccurrenceRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistOperationService {
    private final ChecklistOperationRepository checklistOperationRepository;
    private final ChecklistService checklistService;
    private final ChecklistOperationMapper mapper;
    private final ApplicationEventPublisher eventPublisher;
    private final ChecklistOperationResultService resultService;
    private final WorkOrderLocationService workOrderLocationService;
    private final FlowService flowService;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderService workOrderService;
    private final ChecklistAlertQueueRepository checklistAlertQueueRepository;
    private final ChecklistOccurrenceRepository checklistOccurrenceRepository;
    private final AnalyticsApiClient analyticsApiClient;

    private final DepartmentSummaryService departmentSummaryService;

    private static final long STANDARD_DURATION_HOURS = 4;
    private static final long STANDARD_DURATION_MINUTES = STANDARD_DURATION_HOURS * 60;

    @Transactional
    public ChecklistOperation startChecklistOperation(Long workOrderId, Long checklistId, Long flowId, ChecklistOperationType type) {
        WorkOrder workOrder = workOrderService.getWorkOrderById(workOrderId);

        if (!Status.IN_PROGRESS.equals(workOrder.getStatus()) && !Status.NO_STARTED.equals(workOrder.getStatus())) {
            throw new IllegalStateException("WorkOrder must be IN_PROGRESS or NO_STARTED to start checklist execution.");
        }

        Checklist checklist = checklistService.getChecklistById(checklistId);
        validateChecklistSelection(checklist);

        Flow flow = null;
        if (flowId != null) {
            flow = flowService.getFlowById(flowId);
            validateFlowSelection(flow);
        }

        ChecklistOperation operation = checklistOperationRepository.getChecklistOperationByWorkOrder(workOrder);

        if (operation == null) {
            operation = new ChecklistOperation();
            operation.setWorkOrder(workOrder);
            operation.setStatus(CheckListOperationStatus.INCOMING);
        }

        if (CheckListOperationStatus.FINISHED.equals(operation.getStatus())) {
            throw new IllegalStateException("Checklist operation already finished for this WorkOrder.");
        }

        operation.setChecklist(checklist);
        operation.setFlow(flow);
        operation.setType(type);
        operation.setPartNumber(workOrder.getPartNumber());
        operation.setSmtLine(workOrder.getSmtLine());

        operation = checklistOperationRepository.save(operation);

        startChecklistOperation(operation.getId());

        return operation;
    }

    private void validateChecklistSelection(Checklist checklist) {
        if (!checklist.isEnable()) {
            throw new IllegalStateException("ChecklistTemplate cannot be disabled.");
        }

        if (!ChecklistAprovStatus.APPROVED.equals(checklist.getStatus())) {
            throw new IllegalStateException("ChecklistTemplate must be approved.");
        }
    }

    private void validateFlowSelection(Flow flow) {
        if (!UseToEnum.AUTO_SCALE.equals(flow.getUseTo())) {
            throw new IllegalStateException("Selected flow must be AUTO_SCALE.");
        }

        if (!Boolean.TRUE.equals(flow.getEnabled())) {
            throw new IllegalStateException("Selected flow must be enabled.");
        }
    }

    public Page<ChecklistOperationResponseDTO> getAllChecklistOperation(
            ChecklistOperationNextTabFilterTerms filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<ChecklistOperation> spec = ChecklistOperationSpecification.nextCheckListOperationFilters(
                filters,
                startDate,
                endDate,
                pageable.getSort()
        );

        Pageable pageableForDb = PageableUtils.pageableWithoutSort(pageable);

        return checklistOperationRepository
                .findAll(spec, pageableForDb)
                .map(op -> {
                    ChecklistOperationResponseDTO dto = mapper.toResponseDTO(op);
                    dto.setCurrentLocation(workOrderLocationService.currentLocationWorkOrder(op.getWorkOrder().getId()));
                    return dto;
                });
    }

    public long calculateDurationInMinutes(ChecklistOperation operation) {
        if (operation.getStartTime() == null || operation.getEndTime() == null) {
            return 0L;
        }
        return Duration.between(operation.getStartTime(), operation.getEndTime()).toMinutes();
    }

    public long calculateDelayInMinutes(ChecklistOperation operation) {
        if (operation.getStartTime() == null || operation.getEndTime() == null) {
            return 0L;
        }

        long durationInMinutes = calculateDurationInMinutes(operation);
        return Math.max(0L, durationInMinutes - STANDARD_DURATION_MINUTES);
    }


    public Page<ChecklistOperationResponseDTO> getAllChecklistOperationForHistoryTab(
            ChecklistOperationHistoryTabFilterTerms filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<ChecklistOperation> spec = ChecklistOperationSpecification.historyCheckListOperationFilters(
                filters,
                startDate,
                endDate,
                pageable.getSort()
        );

        Page<ChecklistOperation> operations = checklistOperationRepository.findAll(spec, pageable);

        return operations.map(operation -> {
            ChecklistOperationResponseDTO dto = mapper.toResponseDTO(operation);

            dto.setTotalTime(operation.calculateDurationInMinutes());

            String currentLocation = workOrderLocationService.currentLocationWorkOrder(operation.getWorkOrder().getId());
            dto.setCurrentLocation(currentLocation);

            long delayInMinutes = calculateDelayInMinutes(operation);
            dto.setDelayTime(delayInMinutes);

            return dto;
        });

    }

    public List<ChecklistOperationResponseDTO> getLastOperationsFromLines() {
        List<ChecklistOperation> checklistOp = this.checklistOperationRepository.findLatestOperationsByLineSmt(LocalDateTime.now());
        List<ChecklistOperationResponseDTO> dtos = checklistOp.stream().map(mapper::toResponseDTO).toList();

        List<Long> operationIds = checklistOp.stream().map(ChecklistOperation::getId).toList();
        Map<Long, Long> occurrenceCounts = operationIds.isEmpty() ? Map.of() :
                checklistOccurrenceRepository.countGroupedByOperationIds(operationIds).stream()
                        .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));

        dtos.forEach(dto -> dto.setOccurrencesCount(occurrenceCounts.getOrDefault(dto.getId(), 0L)));

        return dtos;
    }

    public ChecklistOperationWithItemsResponseDTO getChecklistOperationById(Long id) {

        ChecklistOperation checklistOp = checklistOperationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Checklist Operation not found for ID: " + id
                ));

        ChecklistOperationWithItemsResponseDTO dto =
                mapper.toResponseWithItemsDTO(checklistOp);

        Set<Long> escalatedResultIds =
                checklistAlertQueueRepository
                        .findWithDispatchedResultIdsByOperationId(id)
                        .stream()
                        .flatMap(q -> Arrays.stream(
                                q.getDispatchedResultIds().split(",")
                        ))
                        .map(s -> Long.parseLong(s.trim()))
                        .collect(Collectors.toSet());

        if (!escalatedResultIds.isEmpty() && dto.getResults() != null) {

            dto.getResults().forEach(result -> {

                if (escalatedResultIds.contains(result.getId())) {
                    result.setAutoEscalation(true);
                }

            });

        }

        if (checklistOp.getFlow() != null) {
            dto.setFlowTitle(checklistOp.getFlow().getTitle());

            List<AutoScaleParticipantDTO> participants = checklistOp.getFlow().getRegistration().stream()
                    .filter(r -> r.getResponsibility() == UserResponsibility.TECHNICIAN
                            || r.getResponsibility() == UserResponsibility.COORDINATOR
                            || r.getResponsibility() == UserResponsibility.MANAGER
                            || r.getResponsibility() == UserResponsibility.OBSERVER)
                    .sorted(Comparator.comparingInt(r -> r.getPosition() != null ? r.getPosition() : 0))
                    .map(r -> AutoScaleParticipantDTO.builder()
                            .registrationNumber(r.getUser() != null ? r.getUser().getRegistrationNumber() : null)
                            .name(r.getUser() != null && r.getUser().getEmployee() != null
                                    ? r.getUser().getEmployee().getFullName() : null)
                            .responsibility(r.getResponsibility().name())
                            .delayMinutes(r.getDelayMinutes())
                            .position(r.getPosition())
                            .build())
                    .collect(Collectors.toList());
            dto.setAutoScaleParticipants(participants);
        }

        if (dto.getChecklist() != null
                && dto.getChecklist().getItensChecklist() != null
                && dto.getResults() != null) {

            dto.setDepartmentSummary(
                    departmentSummaryService.buildSummary(dto)
            );

        }

        return dto;
    }


    @Transactional
    public void startChecklistOperation(Long checklistOperationId) {
        ChecklistOperation operation = this.checklistOperationRepository.findById(checklistOperationId)
                .orElseThrow(() -> new EntityNotFoundException("Checklist não encontrado"));

        if (operation.getChecklist() == null) {
            throw new ResourceNotFoundException("ChecklistTemplate cannot be null.");
        }

        if (!operation.getChecklist().isEnable()) {
            throw new IllegalStateException("ChecklistTemplate cannot be disabled.");
        }

        if (operation.getStatus().equals(CheckListOperationStatus.IN_EXECUTION)) {
            throw new IllegalStateException("Checklist already in execution. Operation ID: .");
        }

        if (operation.getStatus().equals(CheckListOperationStatus.FINISHED)) {
            throw new IllegalStateException("Checklist already finished.");
        }

        List<ChecklistOperation> auxOp = this.checklistOperationRepository.findByWorkOrderPartNumberAndSmtLineExecution(
            operation.getPartNumber(),
            operation.getSmtLine()
        );

        if (!auxOp.isEmpty()) {
            throw new IllegalStateException("Já existe um checklist com o mesmo Part Number em execução nesta linha SMT.");
        }

        operation.setStatus(CheckListOperationStatus.IN_EXECUTION);
        operation.setStartTime(LocalDateTime.now());

        String tipoLinha = operation.getType() != null ? operation.getType().name().toLowerCase() : null;
        Long analyticsChangeoverId = analyticsApiClient.openChangeover(
                operation.getPartNumber(),
                operation.getSmtLine(),
                tipoLinha,
                User.getCurrentUserId()
        );
        operation.setAnalyticsChangeoverId(analyticsChangeoverId);

        WorkOrder workOrder = operation.getWorkOrder();
        Status previousWoStatus = workOrder.getStatus();
        if (!Status.IN_PROGRESS.equals(previousWoStatus)) {
            workOrder.setStatus(Status.IN_PROGRESS);
            workOrderRepository.save(workOrder);
            eventPublisher.publishEvent(new WorkOrderStatusUpdatedEvent(workOrder.getId(), previousWoStatus, Status.IN_PROGRESS));
        }

        if (operation.getResults() == null || operation.getResults().isEmpty()) {
            List<ChecklistOperationResult> auxList = new ArrayList<>();
            for (ChecklistItens item : operation.getChecklist().getChecklistItens()) {
                ChecklistOperationResult checklistOperationResult = this.resultService.getEmptyResults(operation, item);
                auxList.add(checklistOperationResult);
            }
            operation.setResults(this.resultService.saveAll(auxList));
        }

        ChecklistOperation started = this.checklistOperationRepository.save(operation);

        String idLinhaSmt = started.getWorkOrder().getSmtLine();
        ChecklistOperationStartDTO data = new ChecklistOperationStartDTO(started.getId(), idLinhaSmt);
        this.eventPublisher.publishEvent(new ChecklistOperationStartEvent(data));
    }

    public List<PartNumberDTO> getAvailablePartNumbers() {
        List<String> partNumbers = checklistOperationRepository.findAllDistinctPartNumbers();

        return partNumbers.stream()
                .map(PartNumberDTO::new)
                .toList();
    }

    public List<SmtLineDTO> getAvailableSmtLines() {
        List<String> smtLines = checklistOperationRepository.findAllDistinctSmtLines();

        return smtLines.stream()
                .map(SmtLineDTO::new)
                .toList();
    }

}