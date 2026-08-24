
package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.assembly.*;
import com.foxconn.smtchangeover.dto.assemblyView.AssemblyViewResponseDTO;
import com.foxconn.smtchangeover.enums.AssemblyChangeState;
import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.event.emit.assembly.*;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.history.AssemblyHistoryService;
import com.foxconn.smtchangeover.model.Assembly;
import com.foxconn.smtchangeover.model.AssemblyUnifiedView;
import com.foxconn.smtchangeover.model.AssemblyUnifiedViewSpecification;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.AssemblyPausedRepository;
import com.foxconn.smtchangeover.repository.AssemblyRepository;
import com.foxconn.smtchangeover.repository.AssemblyUnifiedViewRepository;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.support.DefaultStateMachineContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AssemblyService {

    private final AssemblyRepository assemblyRepository;
    private final AssemblyPausedRepository assemblyPausedRepository;
    private final AssemblyUnifiedViewRepository assemblyUnifiedViewRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;
    private final AssemblyHistoryService assemblyHistoryService;
    private final StateMachineFactory<AssemblyStatus, AssemblyChangeState> stateMachineFactory;


    @Transactional(readOnly = true)
    public Page<AssemblyViewResponseDTO> getActiveAssemblies(MultiValueMap<String, String> filters, Pageable pageable) {
        Specification<AssemblyUnifiedView> spec = AssemblyUnifiedViewSpecification.buildActiveSpecification(filters);
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "uploadedAt"));
        }

        return assemblyUnifiedViewRepository.findAll(spec, pageable).map(AssemblyViewResponseDTO::fromView);
    }

    private void sendEvent(Assembly assembly, AssemblyChangeState event) {
        // 1. Restaura a máquina no estado atual da entidade
        StateMachine<AssemblyStatus, AssemblyChangeState> sm = stateMachineFactory.getStateMachine(assembly.getId().toString());
        sm.stop();
        sm.getStateMachineAccessor().doWithAllRegions(accessor ->
                accessor.resetStateMachine(new DefaultStateMachineContext<>(assembly.getStatus(), null, null, null)));
        sm.start();

        // 2. Cria a mensagem levando a entidade no Header para as Actions usarem
        Message<AssemblyChangeState> message = MessageBuilder
                .withPayload(event)
                .setHeader("assembly", assembly)
                .build();


        // 3. Dispara o evento
        boolean result = sm.sendEvent(message);

        if (result) {
            // Se a máquina aceitou, atualizamos o status e salvamos (Envers captura aqui)
            assemblyRepository.save(assembly);
        } else {
            throw new IllegalStateException("Transição inválida de " + assembly.getStatus() + " para " + event);
        }
    }


    @Transactional(readOnly = true)
    public Page<AssemblyViewResponseDTO> getHistoryAssemblies(
            MultiValueMap<String, String> filters,
            LocalDateTime start,
            LocalDateTime end,
            Pageable pageable) {

        Specification<AssemblyUnifiedView> spec = AssemblyUnifiedViewSpecification.buildHistorySpecification(filters, start, end);

        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "uploadedAt"));
        }

        return assemblyUnifiedViewRepository.findAll(spec, pageable).map(AssemblyViewResponseDTO::fromView);
    }

    @Transactional
    public void startAssembly(AssemblyStartRequestDTO requestDTO) {
        Long workOrderId = requestDTO.getWorkOrderId();

        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work Order not found for ID: " + workOrderId));

        AssemblyUnifiedView view = assemblyUnifiedViewRepository.findByWorkOrderId(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Assembly view not found"));

        if (!view.isSeparationCompleted()) {
            throw new IllegalStateException("A work order não pode ser processada em Montagem antes da conclusão da etapa de Separação.");
        }

        Assembly assembly = findOrCreateAssembly(workOrder);

        assembly.setStartTime(LocalDateTime.now());
        assembly.setStartedBy(requestDTO.getStartedBy());

        sendEvent(assembly, AssemblyChangeState.START);
        eventPublisher.publishEvent(new AssemblyStartedEvent(assembly));
    }

    @Transactional
    public void pauseAssembly(AssemblyPauseRquestDTO assemblyPaused) {
        Assembly assembly = assemblyRepository.findById(assemblyPaused.getAssemblyId())
                .orElseThrow(() -> new ResourceNotFoundException("Assembly not found"));

        sendEvent(assembly, AssemblyChangeState.PAUSE);
        assemblyPausedRepository.findTopByAssemblyAndResumedAtIsNull(assembly)
                .ifPresent(
                        paused -> paused.setJustification(assemblyPaused.getJustification())
                );
        eventPublisher.publishEvent(new AssemblyPausedEvent(assembly));
    }

    @Transactional
    public void resumeAssembly(Long assemblyId) {
        Assembly assembly = assemblyRepository.findById(assemblyId)
                .orElseThrow(() -> new ResourceNotFoundException("Assembly not found"));

        sendEvent(assembly, AssemblyChangeState.RESUME);
        eventPublisher.publishEvent(new AssemblyResumedEvent(assembly));
    }

    public AssemblyResponseDTO finishAssembly(AssemblyFinishRequestDTO requestDTO) {
        Assembly assembly = assemblyRepository.findByWorkOrderId(requestDTO.getAssemblyId())
                .orElseThrow(() -> new ResourceNotFoundException("Assembly not found for Work Order ID: " + requestDTO.getAssemblyId()));

        assembly.setDoubleCheckPercentage(requestDTO.getDoubleCheckPercentage());
        assembly.setEndTime(LocalDateTime.now());
        assembly.setFinishedBy(requestDTO.getFinishedBy());
        assembly.setJustification(requestDTO.getJustification());

        sendEvent(assembly, AssemblyChangeState.FINISH);
        eventPublisher.publishEvent(new AssemblyFinishedEvent(assembly));

        return AssemblyResponseDTO.fromEntity(assembly);
    }

    public AssemblyResponseDTO resetAssembly(Long assemblyId, String managerUsername) {
        Assembly assembly = assemblyRepository.findById(assemblyId)
                .orElseThrow(() -> new ResourceNotFoundException("Assembly not found with ID: " + assemblyId));

        String previousStatus = assembly.getStatus().getDisplayName();

        // Lógica de Reset
        assembly.setStartTime(null);
        assembly.setEndTime(null);
        assembly.setStartedBy(null);
        assembly.setFinishedBy(null);
        assembly.setRemainingTimeMinutes(null);
        assembly.setJustification("RESET: " + LocalDateTime.now() + " by " + managerUsername);

        sendEvent(assembly, AssemblyChangeState.RESET);

        log.warn("Assembly ID {} was RESET by manager {}. Status changed from {} to {}",
                assemblyId, managerUsername, previousStatus, assembly.getStatus().getDisplayName());

        eventPublisher.publishEvent(new AssemblyStatusUpdatedEvent(assembly, previousStatus));
        return AssemblyResponseDTO.fromEntity(assembly);
    }

    /**
     * Busca uma Assembly pelo ID da Work Order e a converte para DTO.
     */
    @Transactional(readOnly = true)
    public Optional<AssemblyResponseDTO> getAssemblyByWorkOrderId(Long workOrderId) {
        return assemblyRepository.findByWorkOrderId(workOrderId)
                .map(AssemblyResponseDTO::fromEntity);
    }

    // Método chamado pelo EventListener do Warehouse
    @Transactional
    public AssemblyResponseDTO updateMaterialReceivedPercentage(Long workOrderId, Integer newPercentage) {
        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work Order not found for WO ID: " + workOrderId));

        Assembly assembly = findOrCreateAssembly(workOrder);

        Integer previousPercentage = assembly.getMaterialReceivedPercentage();
        assembly.setMaterialReceivedPercentage(newPercentage);

        Assembly savedAssembly = assemblyRepository.save(assembly);

        entityManager.flush();
        entityManager.clear();

        eventPublisher.publishEvent(new AssemblyMaterialUpdatedEvent(savedAssembly, previousPercentage));

        return AssemblyResponseDTO.fromEntity(savedAssembly);
    }

    /**
     * Encontra ou cria uma nova instância de Assembly para a Work Order.
     * Define o tempo padrão (4 horas).
     */
    private Assembly findOrCreateAssembly(WorkOrder workOrder) {
        return assemblyRepository.findByWorkOrderId(workOrder.getId())
                .orElseGet(() -> {
                    Assembly assembly = new Assembly();
                    assembly.setWorkOrder(workOrder);
                    assembly.setMaterialReceivedPercentage(0);
                    assembly.setStandardCycleTime(240);

                    Assembly savedAssembly = assemblyRepository.save(assembly);
                    eventPublisher.publishEvent(new AssemblyCreatedEvent(savedAssembly));

                    return savedAssembly;
                });
    }

    @Transactional(readOnly = true)
    public List<AssemblyPartNumberDTO> getAvailablePartNumbers() {
        List<String> partNumbers = workOrderRepository.findAllDistinctPartNumbers();
        return partNumbers.stream()
                .map(partNumber -> AssemblyPartNumberDTO.builder()
                        .partNumber(partNumber)
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AssemblySmtLineDTO> getAvailableSmtLines() {
        List<String> smtLines = workOrderRepository.findAllDistinctSmtLines();
        return smtLines.stream()
                .map(smtLine -> AssemblySmtLineDTO.builder()
                        .smtLine(smtLine)
                        .build())
                .collect(Collectors.toList());
    }

    public Page<HistoryDTO> getAssemblyHistoryEvents(Long workOrderId, Pageable pageable) {
        return assemblyHistoryService.getCompleteHistoryByWorkOrderId(workOrderId, pageable);
    }
}