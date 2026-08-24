package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.annotations.AuditManualUser;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderPriorityRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderCanceledEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderCreatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderPriorityUpdatedEvent;
import com.foxconn.smtchangeover.event.emit.workOrder.WorkOrderStatusUpdatedEvent;
import com.foxconn.smtchangeover.exceptions.InvalidWorkOrderStateException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.exceptions.WoNumberAlreadyExistsException;
import com.foxconn.smtchangeover.exceptions.WoSapNumberAlreadyExistsException;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.model.WorkOrderFilterSpecification;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderService {
    private final WorkOrderRepository workOrderRepository;
    private final UnprocessedWorkOrderIntegrationService unprocessedWorkOrderIntegrationService;
    private final ApplicationEventPublisher eventPublisher;
    private final RecentlyCanceledWoService recentlyCanceledWoService;
    private final MessageErrorService messageErrorService;
    private static final int NO_PRIORITY = 0;
    private static final int MAX_PRIORITY = 9;

    private void publishPriorityUpdateEvent(Long workOrderId, int oldPriority, int newPriority) {
        eventPublisher.publishEvent(new WorkOrderPriorityUpdatedEvent(workOrderId, oldPriority, newPriority));
    }

    private void publishStatusUpdateEvent(Long workOrderId, Status oldStatus, Status newStatus) {
        eventPublisher.publishEvent(new WorkOrderStatusUpdatedEvent(workOrderId, oldStatus, newStatus));
    }

    private WorkOrder findWorkByIdOrOrFail(Long id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("A work order with this ID or number doesn't exist."));
    }

    private void handlePriorityCascade(WorkOrder updatedWorkOrder, int startingPriority) {
        Specification<WorkOrder> spec = WorkOrderFilterSpecification.priorityGreaterThan(startingPriority);
        Sort order = Sort.by(Sort.Direction.ASC, "priority");
        List<WorkOrder> workOrdersToCascade = workOrderRepository.findAll(spec, order);

        workOrdersToCascade = workOrdersToCascade.stream()
                .filter(wo -> !wo.getId().equals(updatedWorkOrder.getId())).toList();

        int currentPriority = startingPriority;
        for (WorkOrder wo : workOrdersToCascade) {
            currentPriority++;
            wo.setPriority(currentPriority <= MAX_PRIORITY ? currentPriority : NO_PRIORITY);
        }

        workOrderRepository.saveAll(workOrdersToCascade);
        log.info("{} work orders updated in cascade.", workOrdersToCascade.size());
    }

    private void validateWorkOrderIsInProgressToChangePriority(WorkOrder workOrder) {
        if (!workOrder.getStatus().equals(Status.IN_PROGRESS) && !workOrder.getStatus().equals(Status.NO_STARTED)) {
            throw new InvalidWorkOrderStateException(
                    String.format(
                            "Priority can only be changed for Work Orders with status %s or %s. Current status: %s",
                            Status.IN_PROGRESS,
                            Status.NO_STARTED,
                            workOrder.getStatus()
                    )
            );
        }
    }

    private void createUnprocessedWorkOrderIntegration(
            WorkOrder originalWorkOrder,
            WorkOrderRequestDTO workOrderRequestDTO,
            String msg,
            boolean isByIntegration) {

        if (isByIntegration) {
            unprocessedWorkOrderIntegrationService.createUnprocessedWorkOrderIntegration(
                    originalWorkOrder,
                    workOrderRequestDTO,
                    msg
            );
        }
    }

    @Transactional
    @AuditManualUser
    public WorkOrder createWorkOrder(@NotNull WorkOrderRequestDTO workOrderRequestDTO, boolean isByIntegration) {
        String woNumber = workOrderRequestDTO.getWoNumber();

        Optional<WorkOrder> existingWorkOrderByWoNumber = workOrderRepository.findByWoNumberAndWoNumberIsNotNull(woNumber);

        if (existingWorkOrderByWoNumber.isPresent()) {
            String msg = this.messageErrorService.getErrorMessage(WoNumberAlreadyExistsException.class, woNumber);

            log.info(msg);

            this.createUnprocessedWorkOrderIntegration(existingWorkOrderByWoNumber.get(), workOrderRequestDTO, msg, isByIntegration);

            throw new WoNumberAlreadyExistsException(msg);
        }

        Optional<WorkOrder> existingWorkOrderBySapNumber = workOrderRepository.findByWoSapNumber(workOrderRequestDTO.getWoSapNumber());

        if (existingWorkOrderBySapNumber.isPresent()) {
            String msg = this.messageErrorService.getErrorMessage(WoSapNumberAlreadyExistsException.class, workOrderRequestDTO.getWoSapNumber());

            log.info(msg);

            this.createUnprocessedWorkOrderIntegration(existingWorkOrderBySapNumber.get(), workOrderRequestDTO, msg, isByIntegration);

            throw new WoSapNumberAlreadyExistsException(msg);
        }

        WorkOrder savedWorkOrder = workOrderRepository.save(
                workOrderRequestDTO.toEntity()
        );

        eventPublisher.publishEvent(new WorkOrderCreatedEvent(savedWorkOrder));

        return savedWorkOrder;
    }

    public WorkOrder getWorkOrderById(Long workOrderId) {
        Optional<WorkOrder> workOrder = workOrderRepository.findById(workOrderId);
        return workOrder.orElseThrow(() ->
                new ResourceNotFoundException("Work order with ID " + workOrderId + " not found.")
        );
    }

    public Boolean existWorkOrderInProgressByPartNumber(String partNumber) {
        Specification<WorkOrder> spec = WorkOrderFilterSpecification.existWorkOrderInProgressByPartNumber(partNumber);
        return workOrderRepository.exists(spec);
    }

    public List<WorkOrder> getWorkOrderInProgressByPartNumber(String partNumber) {
        Specification<WorkOrder> spec = WorkOrderFilterSpecification.findInProgressByPartNumber(partNumber);
        return workOrderRepository.findAll(spec);
    }

    public Page<WorkOrder> getAllWorkOrdersForCurrentViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        boolean hasPriorityAscSort = pageable.getSort().stream()
                .anyMatch(order -> "priority".equals(order.getProperty()) &&
                        order.getDirection() == Sort.Direction.ASC);

        boolean hasDateSort = pageable.getSort().stream()
                .anyMatch(order -> "openedAt".equals(order.getProperty()));

        Specification<WorkOrder> spec = WorkOrderFilterSpecification.currentWorkOrderFilters(
                filters,
                startDate,
                endDate,
                pageable.getSort(),
                hasPriorityAscSort,
                hasDateSort
        );
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must be after start date");
        }
        if (pageable.getSort().isSorted()) {
            pageable.getSort().forEach(order -> {
                String direction = order.getDirection().toString().toLowerCase();
                if (!direction.equals("asc") && !direction.equals("desc")) {
                    throw new InvalidDataAccessApiUsageException("Sort direction must be 'asc' or 'desc'");
                }
            });
        }
        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
        if (hasPriorityAscSort && hasDateSort) {
            List<Sort.Order> filteredOrders = pageable.getSort().stream()
                    .filter(order -> !"priority".equals(order.getProperty()) &&
                            !"openedAt".equals(order.getProperty()))
                    .collect(Collectors.toList());

            Sort filteredSort = filteredOrders.isEmpty() ? Sort.unsorted() : Sort.by(filteredOrders);
            pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), filteredSort);
        } else if (hasPriorityAscSort) {
            List<Sort.Order> filteredOrders = pageable.getSort().stream()
                    .filter(order -> !"priority".equals(order.getProperty()))
                    .collect(Collectors.toList());

            Sort filteredSort = filteredOrders.isEmpty() ? Sort.unsorted() : Sort.by(filteredOrders);
            pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), filteredSort);
        } else {
            pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
        }


        return workOrderRepository.findAll(spec, pageRequest);
    }


    public Page<WorkOrder> getAllWorkOrdersForHistoryViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<WorkOrder> spec = WorkOrderFilterSpecification.historyWorkOrderFilters(
                filters,
                startDate,
                endDate,
                pageable.getSort()
        );

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());

        return workOrderRepository.findAll(spec, pageRequest);
    }

    @Transactional
    public void cancelWorkOrder(Long workOrderId) {
        WorkOrder wo = findWorkByIdOrOrFail(workOrderId);
        Status oldStatus = wo.getStatus();
        Status newStatus = Status.CANCELLED;

        if (wo.getStatus().equals(Status.CANCELLED)) {
            throw new InvalidWorkOrderStateException(
                    String.format(
                            "Current status cannot be %s to try to cancel a Work Order. Current status: %s",
                            newStatus,
                            oldStatus
                    )
            );
        }

        wo.setStatus(newStatus);
        wo.setPriority(null);

        workOrderRepository.save(wo);
        recentlyCanceledWoService.recordCancellation(wo);
        publishStatusUpdateEvent(wo.getId(), oldStatus, newStatus);
        eventPublisher.publishEvent(new WorkOrderCanceledEvent(wo));
    }

    @Transactional
    public void setWorkOrderPrioritySwitched(@NotNull WorkOrderPriorityRequestDTO requestDTO) {

        WorkOrder workOrder = findWorkByIdOrOrFail(requestDTO.getId());
        validateWorkOrderIsInProgressToChangePriority(workOrder);

        int oldPriority = workOrder.getPriority();
        int newPriority = requestDTO.getPriority();

        workOrder.setPriority(newPriority);
        Specification<WorkOrder> spec = WorkOrderFilterSpecification.priorityEqualTo(newPriority);
        Sort order = Sort.by(Sort.Direction.ASC, "priority");
        List<WorkOrder> workOrdersPriorityEquals = workOrderRepository.findAll(spec, order);

        workOrdersPriorityEquals
                .stream()
                .filter(wo -> !wo.getId().equals(workOrder.getId()))
                .forEach(wo -> wo.setPriority(NO_PRIORITY));

        workOrderRepository.saveAll(workOrdersPriorityEquals);

        publishPriorityUpdateEvent(workOrder.getId(), oldPriority, newPriority);


    }

    @Transactional
    public void setWorkOrderPriorityInCascade(@NotNull WorkOrderPriorityRequestDTO requestDTO) {
        WorkOrder workOrder = findWorkByIdOrOrFail(requestDTO.getId());

        validateWorkOrderIsInProgressToChangePriority(workOrder);

        int oldPriority = workOrder.getPriority();
        int newPriority = requestDTO.getPriority();


        workOrder.setPriority(newPriority);
        workOrderRepository.save(workOrder);

        handlePriorityCascade(workOrder, newPriority);

        publishPriorityUpdateEvent(workOrder.getId(), oldPriority, newPriority);
    }

    public List<PartNumberDTO> getAvailablePartNumbers() {
        List<String> partNumbers = workOrderRepository.findAllDistinctPartNumbers();

        return partNumbers.stream()
                .map(PartNumberDTO::new)
                .toList();
    }

    public List<SmtLineDTO> getAvailableSmtLines() {
        List<String> smtLines = workOrderRepository.findAllDistinctSmtLines();

        return smtLines.stream()
                .map(SmtLineDTO::new)
                .toList();
    }

    public List<WorkOrder> searchWorkOrder(String keyword) {
        return workOrderRepository.searchWorkOrder(keyword);
    }
}