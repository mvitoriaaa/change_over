package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.wf.WfRequestDTO;
import com.foxconn.smtchangeover.dto.wfView.WfViewResponseDTO;
import com.foxconn.smtchangeover.enums.FeederListStatus;
import com.foxconn.smtchangeover.enums.WfStatus;
import com.foxconn.smtchangeover.event.emit.wf.WfCreatedEvent;
import com.foxconn.smtchangeover.event.emit.wf.WfUnifiedViewCreatedEvent;
import com.foxconn.smtchangeover.event.emit.wf.WfUpdatedEvent;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.FeederListRepository;
import com.foxconn.smtchangeover.repository.WfRepository;
import com.foxconn.smtchangeover.repository.WfUnifiedViewRepository;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import jakarta.validation.constraints.NotNull;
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
public class WfService {

    private final WorkOrderRepository workOrderRepository;
    private final WfRepository wfRepository;
    private final FeederListRepository feederListRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final WfUnifiedViewRepository wfUnifiedViewRepository;


    @Transactional
    public Wf createWf(
            @NotNull WfRequestDTO wfRequestDTO
    ) {

        String partNumber = wfRequestDTO.getPartNumber();
        String woSap = wfRequestDTO.getWoSap();
        String smtLine = wfRequestDTO.getSmtLine();

        wfRepository.findTopByPartNumberAndSmtLineAndWoSapFkOrderByIdDesc(partNumber, smtLine, woSap)
                .ifPresent(lastWf -> {
                    if (WfStatus.COMPLETED.equals(lastWf.getStatus())) {
                        throw new IllegalStateException(
                                "A WF for Part Number " + partNumber + ", SMT Line " + smtLine +
                                " and WO SAP " + woSap + " is already up to date.");
                    }
                });

        Wf wf = wfRequestDTO.toEntity();
        wf.setUserCreation(User.getLoggedUser().getUsername());
        String version = generateVersion(partNumber, woSap);

        List<FeederList> feederList = feederListRepository.findAllByPartNumberOrderByCreatedAtAsc(wf.getPartNumber());
        if (feederList.isEmpty()) {
            throw new EntityNotFoundException("No Feeder List found for this part number");
        }

        FeederList lastFeederList = feederList.getLast();
        if (!lastFeederList.getIsCreatedByLastBom()) {
            throw new IllegalStateException("Feeder List is not linked with last B.O.M");
        }

        wf.setIsCreatedByFeederList(true);
        wf.completed();
        wf.setVersion(version);

        wfRepository.save(wf);

        WfUnifiedView wfUnifiedView = wfUnifiedViewRepository.findByWoSapNumber(woSap).orElse(new WfUnifiedView());

        eventPublisher.publishEvent(new WfCreatedEvent(wf));
        eventPublisher.publishEvent(new WfUnifiedViewCreatedEvent(wfUnifiedView));

        return wf;
    }

    public Page<WfViewResponseDTO> getAllWfForCurrentViewTab(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        Specification<WfUnifiedView> spec = WfSpecification.currentWfUnifiedViewFilters(
                filters,
                startDate,
                endDate,
                sortedPageable.getSort());

        Page<WfUnifiedView> pageResult = wfUnifiedViewRepository.findAll(spec, sortedPageable);

        return pageResult.map(WfViewResponseDTO::fromView);
    }

    public List<PartNumberDTO> getAvailablePartNumbers() {
        List<String> partNumbers = wfRepository.findAllDistinctPartNumbers();
        List<String> partNumberFeeder = feederListRepository.findAllDistinctPartNumbers();
        List<String> partNumberWo = workOrderRepository.findAllDistinctPartNumbers();

        partNumberFeeder.stream()
                .filter(partnumber -> !partNumbers.contains(partnumber))
                .forEach(partNumbers::add);
        partNumberWo.stream()
                .filter(partnumber -> !partNumbers.contains(partnumber))
                .forEach(partNumbers::add);


        return partNumbers.stream()
                .map(PartNumberDTO::new)
                .toList();
    }

    private String generateVersion(String partNumber, String woSap) {
        int counted = wfRepository.countWfByPartNumberAndWoSapFk(partNumber, woSap);
        return String.format("%02d", counted + 1);
    }

    @Transactional
    public void setWfNeedsBeGenerated(Bom feederList) {
        List<Wf> wfs = wfRepository.findAllByPartNumberOrderByIdDesc(feederList.getPartNumber());

        wfs.forEach(wf -> {
            wf.setIsCreatedByFeederList(false);
            if (!wf.getStatus().equals(WfStatus.IN_PROGRESS)) {
                wf.inProgress();
            }
        });

        if (!wfs.isEmpty()) {
            eventPublisher.publishEvent(new WfUpdatedEvent(wfs.getFirst()));
        }
    }

    public void cancelWfByWorkOrder(WorkOrder workOrder) {
        List<Wf> wfs = wfRepository.findAllByWoSapFkOrderByIdDesc(workOrder.getWoSapNumber());
        for (Wf wf : wfs) {
            wf.cancelled();
        }
        wfRepository.saveAll(wfs);

        wfs.forEach(wf -> eventPublisher.publishEvent(new WfCreatedEvent(wf)));

    }

}
