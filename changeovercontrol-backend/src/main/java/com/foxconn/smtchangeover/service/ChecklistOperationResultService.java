package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.CheckListOperationResultReportRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.CheckListOperationResultReportResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResultRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResultResponseDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.ChecklistOperationResultAction;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationEndEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultReportCreateEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultStartEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistOperationResultUpdateEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderStatusUpdatedEvent;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ForbiddenOperationException;
import com.foxconn.smtchangeover.mapper.ChecklistOperationMapper;
import com.foxconn.smtchangeover.mapper.ChecklistOperationResultMapper;
import com.foxconn.smtchangeover.mapper.ChecklistOperationResultReportMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistOperationResultService {
    private final ChecklistOperationResultRepository resultRepository;
    private final ChecklistOperationResultReportRepository reportRepository;
    private final ChecklistOperationResultOperatorRepository operatorRepository;
    private final ChecklistOperationRepository operationRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ChecklistOperationResultMapper opResultMapper;
    private final ChecklistOperationResultReportMapper opReportMapper;
    private final ChecklistOperationMapper opMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final UserRepository userRepository;
    private final AnalyticsApiClient analyticsApiClient;

    private final DepartmentSummaryService departmentSummaryService;


    public ChecklistOperationResult getEmptyResults(ChecklistOperation operation, ChecklistItens item) {
        ChecklistOperationResult checklistOperationResult = new ChecklistOperationResult();
        checklistOperationResult.setChecklistOperation(operation);
        checklistOperationResult.setChecklistItem(item);
        return checklistOperationResult;
    }

    public List<ChecklistOperationResult> saveAll(List<ChecklistOperationResult> results) {
        return this.resultRepository.saveAll(results);
    }

    @Transactional
    public ChecklistOperationResultResponseDTO updateResult(ChecklistOperationResultRequestDTO result, Long checklistOperationResultId) {
        ChecklistOperationResult opResult = this.resultRepository.findById(checklistOperationResultId)
                .orElseThrow(() -> new EntityNotFoundException("Resposta não encontrada"));

        User user = User.getLoggedUser();
        if (user == null) throw new EntityNotFoundException("Usuário não encontrado");

        if (opResult.getStartTime() == null) {
            throw new UnsupportedOperationException("This checklist item is not initiated yet. Cannot be updated before starting.");
        }

        if (opResult.getEndTime() != null) {
            throw new UnsupportedOperationException("This checklist item is already finished. Cannot be updated anymore. ");
        }

        opResult.setValue(result.getValue());

        if (opResult.getValue() != null && !opResult.getValue().trim().isEmpty() && !opResult.getValue().equals("NAO")) {
            opResult.setEndTime(LocalDateTime.now());
        }

        ChecklistOperationResultOperator operatorAction = new ChecklistOperationResultOperator(
                null,
                ChecklistOperationResultAction.RESPONSE.name(),
                LocalDateTime.now(),
                result.getValue(),
                user.getRegistrationNumber(),
                user.getEmployee().getFullName(),
                opResult
        );
        this.operatorRepository.save(operatorAction);

        ChecklistOperationResult updated = this.resultRepository.save(opResult);

        // --- LÓGICA DE VERIFICAÇÃO DE CONCLUSÃO ---
        ChecklistOperation operation = opResult.getChecklistOperation();

        long totalItems = operation.getResults().size();
        long itemsFilled = operation.getResults().stream()
                .filter(r -> r.getEndTime() != null)
                .count();

        if (itemsFilled >= totalItems && totalItems > 0) {
            operation.setStatus(CheckListOperationStatus.FINISHED);
            operation.setEndTime(LocalDateTime.now());
            operation = this.operationRepository.save(operation);

            log.info("Checklist Operation {} finalizada: todos os {} itens foram preenchidos.",
                    operation.getId(), itemsFilled);
            this.eventPublisher.publishEvent(new ChecklistOperationEndEvent(
                    opMapper.toWebsocketEndDTO(operation)
            ));

            analyticsApiClient.closeChangeover(operation.getAnalyticsChangeoverId());

            WorkOrder workOrder = operation.getWorkOrder();
            Status oldStatus = workOrder.getStatus();
            workOrder.setStatus(Status.COMPLETED);
            workOrderRepository.save(workOrder);

            log.info("WorkOrder {} atualizada para COMPLETED após finalização da operação {}.",
                    workOrder.getId(), operation.getId());
            this.eventPublisher.publishEvent(new WorkOrderStatusUpdatedEvent(
                    workOrder.getId(), oldStatus, Status.COMPLETED
            ));
        }

        // Publica o evento via WebSocket


        // Publica o evento via WebSocket
        this.eventPublisher.publishEvent(
                new ChecklistOperationResultUpdateEvent(
                        this.opResultMapper.toUpdateWebsocketDTO(
                                updated,
                                user.getRegistrationNumber()
                        ),
                        operation.getId(),
                        departmentSummaryService.buildSummary(operation)
                )
        );

//        System.out.println("thales tava aqui: " + this.opResultMapper.toResponseDTO(updated));
        return this.opResultMapper.toResponseDTO(updated);

    }

    @Transactional
    public CheckListOperationResultReportResponseDTO createResultReport(CheckListOperationResultReportRequestDTO report, Long checklistOperationResultId) {
        ChecklistOperationResult opResult = this.resultRepository.findById(checklistOperationResultId)
                .orElseThrow(() -> new EntityNotFoundException("Resposta não econtrada"));

        ChecklistOperationResultReport newReport = new ChecklistOperationResultReport(
                null,
                opResult,
                report.getReport(),
                LocalDateTime.now()
        );
        newReport = this.reportRepository.save(newReport);

        this.eventPublisher.publishEvent(new ChecklistOperationResultReportCreateEvent(
                this.opReportMapper.toWebsocketDTO(newReport, report.getOperatorId()),
                opResult.getChecklistOperation().getId())
        );
        return this.opReportMapper.toResponseDTO(newReport);
    }

    private void validateDepartmentAuthorization(ChecklistOperationResult opResult, List<Long> operatorDepartmentIds) {
        Long activityDepartmentId = opResult.getChecklistItem().getDepartment().getId();

        if (activityDepartmentId == null || operatorDepartmentIds == null || operatorDepartmentIds.isEmpty()) {
            throw new IllegalArgumentException("Informações de departamento não encontradas");
        }

        if (!operatorDepartmentIds.contains(activityDepartmentId)) {
            log.warn("Tentativa de acesso não autorizada: Operador com departamentos {} tentou acessar atividade do departamento {}",
                    operatorDepartmentIds, activityDepartmentId);
            throw new ForbiddenOperationException(
                    String.format("Operador não autorizado. Nenhum dos departamentos do operador (%s) corresponde ao departamento da atividade (%d)",
                            operatorDepartmentIds, activityDepartmentId));
        }

    }

    @Transactional
    public ChecklistOperationResultResponseDTO startResult(Long checklistOperationResultId) {
        ChecklistOperationResult opResult = this.resultRepository.findById(checklistOperationResultId)
                .orElseThrow(() -> new EntityNotFoundException("Resposta não econtrada"));

        User user = userRepository.findById(Objects.requireNonNull(User.getCurrentUserId()))
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        validateDepartmentAuthorization(opResult, user.getEmployee().getCurrentDepartmentsIds());

        if (opResult.getStartTime() == null) opResult.setStartTime(LocalDateTime.now());
        opResult.setValue(null);
        ChecklistOperationResultOperator operatorAction = new ChecklistOperationResultOperator(
                null,
                ChecklistOperationResultAction.PLAY.name(),
                LocalDateTime.now(),
                "",
                user.getRegistrationNumber(),
                user.getEmployee().getFullName(),
                opResult
        );
        this.operatorRepository.save(operatorAction);

        ChecklistOperationResult started = this.resultRepository.save(opResult);
        this.eventPublisher.publishEvent(new ChecklistOperationResultStartEvent(
                this.opResultMapper.toStartWebsocketDTO(started, user.getRegistrationNumber()),
                opResult.getChecklistOperation().getId())
        );
        return this.opResultMapper.toResponseDTO(started);
    }
}