package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.annotations.AuditManualUser;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListRequestDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListResponseDTO;
import com.foxconn.smtchangeover.enums.DocumentType;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListCreatedEvent;
import com.foxconn.smtchangeover.event.emit.feederList.FeederListUpdatedEvent;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.BomRepository;
import com.foxconn.smtchangeover.repository.FeederListRepository;
import com.foxconn.smtchangeover.repository.FeederListUnifiedViewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeederListService {
    private final FileService fileService;
    private final BomRepository bomRepository;
    private final WorkOrderService workOrderService;
    private final FeederListRepository feederListRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final FeederListUnifiedViewRepository feederListUnifiedViewRepository;

    private String prefixNameMinIO(String partNumber, String feederListRevision) {
        return String.format("%s - %s",
                partNumber,
                feederListRevision
        );
    }

    private String generateVersion(String partNumber) {
        int counted = feederListRepository.countFeederListByPartNumber(partNumber);
        return String.format("%04d", counted + 1);
    }

    @Transactional
    @AuditManualUser
    public FeederListResponseDTO createFeederList(MultipartFile multipartFile, FeederListRequestDTO feederListRequestDTO) {
        String partNumber = feederListRequestDTO.getPartNumber();
        String version = generateVersion(partNumber);

        List<FeederList> existingFeederLists = feederListRepository.findAllByPartNumberOrderByCreatedAtAsc(partNumber);
        if (!existingFeederLists.isEmpty()) {
            FeederList lastFeederList = existingFeederLists.getLast();
            if (Boolean.TRUE.equals(lastFeederList.getIsCreatedByLastBom())) {
                throw new IllegalStateException(
                        "A Feeder List for Part Number " + partNumber + " is already up to date.");
            }
        }

        File savedFile = null;

        List<WorkOrder> workOrders;

        boolean existsWorkOrders = workOrderService.existWorkOrderInProgressByPartNumber(partNumber);

        FeederList feederList = feederListRequestDTO.toEntity();
        feederList.setFile(savedFile);
        feederList.setVersion(version);

        feederListRepository.save(feederList);

        if (existsWorkOrders) {
            workOrders = workOrderService.getWorkOrderInProgressByPartNumber(partNumber);
            workOrders.forEach(this::setFeederListToWorkOrder);
        }
        eventPublisher.publishEvent(new FeederListCreatedEvent(feederList));

        return FeederListResponseDTO.fromEntity(feederList);
    }

    @Transactional
    public void setFeederListToWorkOrder(WorkOrder workOrder) {
        String partNumber = workOrder.getPartNumber();

        MultiValueMap<String, String> partNumberFilter = new LinkedMultiValueMap<>();
        partNumberFilter.add("partNumbers", partNumber);

        Specification<FeederList> spec = FeederListFilterSpecification.currentFeederListFilters(partNumberFilter, null, null, null);

        Optional<FeederList> optionalFeederList = feederListRepository.findOne(spec);

        if (optionalFeederList.isEmpty()) {
            log.warn("No Feeder List found for part number {}", partNumber);
            return;
        }

        FeederList feederList = optionalFeederList.get();

        workOrder.setFeederList(feederList);
        log.info("Work order {} is assigned to feeder list {}", workOrder.getId(), feederList.getId());
    }

    public Page<FeederListResponseDTO> getAllFeederListForCurrentViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Specification<FeederListUnifiedView> spec = FeederListFilterSpecification.currentFeederListFilters(
                filters,
                startDate,
                endDate,
                pageable.getSort()
        );

        Pageable pageableForDb = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        Page<FeederListUnifiedView> rawList = feederListUnifiedViewRepository.findAll(spec, pageableForDb);

        return rawList
                .map(FeederListUnifiedView::toFeederList)
                .map(FeederListResponseDTO::fromEntity);
    }

    @Transactional
    public void setFeederListNeedsBeGenerated(Bom bom) {
        String partNumber = bom.getPartNumber();

        List<FeederList> feederLists = feederListRepository.findAllByPartNumber(partNumber);

        if (feederLists.isEmpty()) {
            log.warn("No feeder list found for part number {}", partNumber);
            FeederList feederList = new FeederList();
            feederList.setPartNumber(partNumber);
            feederList.setBom(bom);
            eventPublisher.publishEvent(new FeederListUpdatedEvent(feederList));
            return;
        }

        feederLists.forEach(feederList -> {
            feederList.setIsCreatedByLastBom(false);
            feederList.inProgress();
            log.info("Feeder List {} isn't created by last B.O.M. {}", feederList.getId(), bom.getId());
        });

        eventPublisher.publishEvent(new FeederListUpdatedEvent(feederLists.getFirst()));
    }

    public List<PartNumberDTO> getAvailablePartNumbers() {
        List<String> feederListPartNumbers = feederListRepository.findAllDistinctPartNumbers();
        List<String> bomPartNumbers = bomRepository.findDistinctPartNumbers();

        bomPartNumbers.stream()
                .filter(partNumber -> !feederListPartNumbers.contains(partNumber))
                .forEach(feederListPartNumbers::add);

        return feederListPartNumbers.stream()
                .map(PartNumberDTO::new)
                .toList();
    }
}