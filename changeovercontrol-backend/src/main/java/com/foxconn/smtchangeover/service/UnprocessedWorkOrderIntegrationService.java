package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.annotations.AuditManualUser;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.model.UnprocessedWorkOrderIntegration;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.UnprocessedWorkOrderIntegrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnprocessedWorkOrderIntegrationService {
    private final UnprocessedWorkOrderIntegrationRepository unprocessedWorkOrderIntegrationRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @AuditManualUser
    public void createUnprocessedWorkOrderIntegration(
            @NotNull WorkOrder workOrder,
            WorkOrderRequestDTO workOrderRequestDTO,
            String failureReason
    ) {
        UnprocessedWorkOrderIntegration unprocessedWorkOrderIntegration = new UnprocessedWorkOrderIntegration(
                workOrderRequestDTO.toEntity()
        );
        unprocessedWorkOrderIntegration.setOriginalWorkOrder(workOrder);
        unprocessedWorkOrderIntegration.setFailureReason(failureReason);

        unprocessedWorkOrderIntegrationRepository.save(unprocessedWorkOrderIntegration);
    }
}