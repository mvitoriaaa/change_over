package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.trItem.TrItemDeliveryRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemResponse;
import com.foxconn.smtchangeover.event.emit.tr.*;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.history.TrItemHistoryService;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.TrItemRepository;
import com.foxconn.smtchangeover.repository.TrUnifiedViewRepository;
import com.foxconn.smtchangeover.repository.WfRepository;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrItemService {

    private final TrItemRepository trItemRepository;
    private final TrUnifiedViewRepository trUnifiedViewRepository;
    private final WfRepository wfRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TrItemHistoryService trItemHistoryService;

    @Transactional
    public TrItemResponse createTrItem(TrItemRequest trItemRequest) {
        String woSapNumber = trItemRequest.getWoSapNumber();

        WorkOrder workOrder = workOrderRepository.findByWoSapNumber(woSapNumber).orElseThrow(
                () -> new ResourceNotFoundException("No WorkOrder found for this WO SAP Number: " + woSapNumber)
        );

        Wf wf = wfRepository.findAllByWoSapFkOrderByIdDesc(woSapNumber).stream().findFirst()
                .orElseThrow(
                        () -> new ResourceNotFoundException("No wf found for this WO SAP Number: " + woSapNumber)
                );

        TrItem trItemSave = TrItem.builder()
                .trNumber(trItemRequest.getTrNumber())
                .workOrder(workOrder)
                .wf(wf)
                .build();

        trItemRepository.save(trItemSave);

        eventPublisher.publishEvent(new TrItemCreatedEvent(trItemSave, "Novo Tr Criado!"));

        return TrItemResponse.fromEntity(trItemSave);
    }

    @Transactional
    public TrItemResponse startTrItemSeparation(Long trItemId) {
        TrItem trItem = trItemRepository.findById(trItemId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid TrItem ID."));

        if (!trItem.getWf().getIsCreatedByFeederList()) {
            throw new IllegalArgumentException("Wf not generated");
        }

        trItem.inProgress();

        eventPublisher.publishEvent(new TrItemStartedEvent(trItem, "Separação iniciada!"));

        trItemRepository.save(trItem);

        return TrItemResponse.fromEntity(trItem);
    }

    @Transactional
    public TrItemResponse delivery(TrItemDeliveryRequest trItemDeliveryRequest) {
        Long trItemId = trItemDeliveryRequest.getId();
        int deliveryPercentage = trItemDeliveryRequest.getDeliveryPercentage();
        String justification = trItemDeliveryRequest.getJustification();

        TrItem trItem = trItemRepository.findById(trItemId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid TrItem ID."));

        int updatedDeliveryPercentage = trItem.getDeliveryPercentage() + deliveryPercentage;

        trItem.completed();

        if (updatedDeliveryPercentage > 100.0) {
            String message = String.format(
                    "The new percentage of material delivered is greater than the maximum allowed: %i%% > 100%%",
                    updatedDeliveryPercentage
            );
            throw new IllegalArgumentException(message);
        }

        if (!trItem.getWf().getIsCreatedByFeederList()) {
            throw new IllegalArgumentException("Wf not generated");
        }

        trItem.setDeliveryPercentage(updatedDeliveryPercentage);
        trItem.setPercentageSeparation(updatedDeliveryPercentage);
        trItem.setJustification(justification);

        trItemRepository.save(trItem);

        eventPublisher.publishEvent(new TrItemDeliveredEvent(trItem, "Entrega Realizada com Sucesso!"));
        eventPublisher.publishEvent(new TrDeliveryUpdatedEvent(
                trItem.getWorkOrder().getId(),
                updatedDeliveryPercentage
        ));

        return TrItemResponse.fromEntity(trItem);
    }

    public Page<TrItemResponse> getAllTrItemsToCurrentViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<TrUnifiedView> spec = TrItemSpecification.currentTrItemViewTab(
                filters,
                startDate,
                endDate,
                pageable.getSort()
        );

        Pageable pageableForDb = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        Page<TrUnifiedView> page = trUnifiedViewRepository.findAll(spec, pageableForDb);

        return page
                .map(TrUnifiedView::toTrItem)
                .map(TrItemResponse::fromEntity);
    }

    public Page<TrItemResponse> getAllTrItemsToHistoryViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<TrUnifiedView> spec = TrItemSpecification.historyTrItemViewTab(filters, startDate, endDate, pageable.getSort());

        Pageable pageableForDb = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        Page<TrUnifiedView> page = trUnifiedViewRepository.findAll(spec, pageableForDb);

        return page
                .map(TrUnifiedView::toTrItem)
                .map(TrItemResponse::fromEntity);
    }

    public List<PartNumberDTO> getAvailablePartNumbers() {
        List<String> allDistinctPartNumbers = trUnifiedViewRepository.findAllDistinctPartNumbers();

        return allDistinctPartNumbers.stream()
                .map(PartNumberDTO::new)
                .toList();
    }

    public List<SmtLineDTO> getAvailableSmtLines() {
        List<String> allDistinctSmtLines = trUnifiedViewRepository.findAllDistinctSmtLines();

        return allDistinctSmtLines.stream()
                .map(SmtLineDTO::new)
                .toList();
    }

    public void cancelTrItemByWorkOrder(WorkOrder workOrder) {
        TrItem trItem = trItemRepository.findTrItemByWorkOrder(workOrder).orElse(null);

        if (trItem == null) {
            log.info("Work Order {} has no Tr Item to cancel.", workOrder.getWoSapNumber());
            return;
        }

        trItem.canceled();
        trItemRepository.save(trItem);
        eventPublisher.publishEvent(new TrItemEvent(trItem, "TR Cancelado!"));
    }

    @Transactional
    public void updateTrItemByWf(Wf wf) {
        TrItem trItem = trItemRepository.findByWorkOrder_WoSapNumber(wf.getWoSapFk()).orElse(null);

        if (trItem == null) {
            log.info("No Tr Item found for WF {}", wf.getId());
            eventPublisher.publishEvent(new TrItemEvent(trItem, "Atualização no WF"));
            return;
        }

        if (!wf.getIsCreatedByFeederList()) {
            trItem.setPercentageSeparation(0);
            trItem.setDeliveryPercentage(0);
        }

        trItem.noStarted();
        trItem.setWf(wf);
        trItemRepository.save(trItem);
        eventPublisher.publishEvent(new TrItemEvent(trItem, "Atualização no WF"));
    }

    public Page<HistoryDTO> getTrItemHistory(String workOderSapNumber, Pageable pageable) {
        WorkOrder workOrder = workOrderRepository.findByWoSapNumber(workOderSapNumber).orElse(null);

        return trItemHistoryService.getTrItemHistory(workOrder, pageable);
    }
}