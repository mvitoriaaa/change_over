package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.enums.ChecklistChangeState;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistApprovedEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistPendingEvent;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ForbiddenOperationException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.mapper.ChecklistMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.support.DefaultStateMachineContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistService {

    private final ChecklistRepository checklistRepository;
    private final BomRepository bomRepository;
    private final ChecklistItensRepository itensChecklistRepository;
    private final CommentsItensRepository commentsItensRepository;
    private final EmployeeRepository employeeRepository;
    private final ChecklistMapper mapper;
    private final FlowService flowService;
    private final StateMachineFactory<ChecklistAprovStatus, ChecklistChangeState> stateMachineFactory;
    private final UserReviewChecklistService userReviewChecklistService;
    private final ChecklistNotificationService checklistNotificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final SubItemService subItemService;
    private final ResourceItemsService resourceItemsService;
    private final ChecklistItensService checklistItensService;
    private final RequirementsService requirementsService;
    private final String dateTimeFormatter = "yyyy/MM/dd HH:mm:ss";

    protected void sendStateMachineEvent(Checklist checklist, ChecklistChangeState event) {
        StateMachine<ChecklistAprovStatus, ChecklistChangeState> stateStateMachine = stateMachineFactory
                .getStateMachine(checklist.getId().toString());

        stateStateMachine.stop();
        stateStateMachine.getStateMachineAccessor().doWithAllRegions(accessor ->
                accessor.resetStateMachine(new DefaultStateMachineContext<>(checklist.getStatus(), null, null, null)));
        stateStateMachine.start();

        Message<ChecklistChangeState> message = MessageBuilder
                .withPayload(event)
                .setHeader("checklist", checklist)
                .build();

        boolean result = stateStateMachine.sendEvent(message);

        if (result) {
            checklistRepository.save(checklist);
        } else {
            log.error("Falha ao enviar evento para o state machine do checklist {}", checklist.getId());
            throw new IllegalStateException("Transição inválida para " + checklist.getStatus());
        }
    }

    private String generateDuplicateName(String templateName) {
        try {
            LocalDateTime now = LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault());
            String formattedTimestamp = " -- copied on " + now.format(DateTimeFormatter.ofPattern(dateTimeFormatter));

            if (templateName.contains("copied on")) {
                String[] parts = templateName.split(" -- copied on", 2);
                if (parts.length > 1) {
                    String remainder = parts[1].trim();
                    if (isValidDateTime(remainder)) {
                        return parts[0].trim() + " " + formattedTimestamp;
                    } else {
                        return templateName.trim() + " " + formattedTimestamp;
                    }
                }
            }

            return templateName.trim() + " " + formattedTimestamp;
        } catch (Exception e) {
            return templateName + " copy";
        }
    }

    private boolean isValidDateTime(String input) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(dateTimeFormatter);
            LocalDateTime.parse(input, formatter);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Transactional
    public Checklist createBaseDuplicatedChecklist(Checklist oldChecklist) {
        Map<Long, ChecklistItens> originalToDuplicateItemMap = new HashMap<>();

        Checklist newChecklist = checklistRepository.save(
                Checklist.builder()
                        .templateName(oldChecklist.getTemplateName())
                        .isDefaultTemplate(false)
                        .totalTime(oldChecklist.getTotalTime())
                        .enable(true)
                        .observation(oldChecklist.getObservation())
                        .checklistItens(new ArrayList<>())
                        .flow(oldChecklist.getFlow())
                        .build()
        );

        List<ChecklistItens> newChecklistItensList = checklistItensService.checklistItemCopy(
                oldChecklist,
                newChecklist,
                originalToDuplicateItemMap);

        resourceItemsService.copyResources(originalToDuplicateItemMap);

        subItemService.copySubItems(originalToDuplicateItemMap);

        requirementsService.copyRequirements(oldChecklist, originalToDuplicateItemMap);

        newChecklist.setChecklistItens(newChecklistItensList);

        return newChecklist;
    }

    @Transactional
    public ChecklistResponseDTO updateEnable(Long id, Boolean enable) {
        Checklist checklist = getChecklistById(id);

        forbidIfApprover(checklist);

        checklist.setEnable(enable);

        checklist = checklistRepository.save(checklist);

        return mapper.toResponse(checklist);
    }

    public ItensChecklistSummaryResponseDTO findChecklistWithItens(Long id) {
        Checklist checklist = getChecklistById(id);

        List<ItensChecklistSummaryResponseDTO.Item> itens = checklist.getChecklistItens().stream()
                .map(itensChecklist -> ItensChecklistSummaryResponseDTO.Item.builder()
                        .id(itensChecklist.getId())
                        .description(itensChecklist.getDescription())
                        .activityTime(itensChecklist.getActivityTime())
                        .postName(itensChecklist.getPost().getName())
                        .departmentName(itensChecklist.getDepartment().getDescription() != null ? itensChecklist.getDepartment().getDescription() : itensChecklist.getDepartment().getName())
                        .position(itensChecklist.getPosition())
                        .build()
                ).toList();


        Flow approvalFlow = checklist.getFlow();

        ItensChecklistSummaryResponseDTO.ApprovalFlowSummary approvalFlowResponse = approvalFlow != null
                ? ItensChecklistSummaryResponseDTO.ApprovalFlowSummary.builder()
                .id(approvalFlow.getId())
                .title(approvalFlow.getTitle())
                .createdBy(approvalFlow.getCreatedBy())
                .build()
                : null;

        return ItensChecklistSummaryResponseDTO.builder()
                .id(checklist.getId())
                .templateName(checklist.getTemplateName())
                .isDefaultTemplate(checklist.getIsDefaultTemplate())
                .status(checklist.getStatus())
                .enable(checklist.isEnable())
                .createdBy(checklist.getCreatedBy())
                .totalTime(checklist.getTotalTime())
                .duplicate(checklist.isDuplicate())
                .observation(checklist.getObservation())
                .savedAt(checklist.getUpdatedAt())
                .itens(itens)
                .approvalFlows(approvalFlowResponse)
                .build();
    }

    public List<ChecklistResponseDTO> findApprovedTemplates() {
        List<Checklist> checklistList = checklistRepository.findApprovedTemplate();

        if (checklistList.isEmpty()) {
            throw new EntityNotFoundException("Nenhum checklist válido encontrado para os critérios informados");
        }

        return checklistList.stream()
                .map(ChecklistResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public ItensChecklistSummaryResponseDTO setFlowToChecklist(Long checklistId, Long flowId) {
        var checklist = getChecklistById(checklistId);

        forbidIfApprover(checklist);

        Flow flow = flowService.getFlowById(flowId);

        checklist.setFlow(flow);

        checklistRepository.save(checklist);

        return this.findChecklistWithItens(checklistId);
    }

    @Transactional
    public Checklist createChecklist(ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> dto) {
        Checklist checklist = dto.getChecklist().toEntity();

        boolean exists = checklistRepository.existsByTemplateName(dto.getChecklist().getTemplateName());

        if (exists) {
            throw new ResourceAlreadyExistsException("Já existe um checklist com esse nome de template");
        }

        checklist.setEnable(true);
        checklist.setIsDefaultTemplate(false);

        return checklistRepository.save(checklist);
    }

    public Page<ChecklistResponseDTO> getFilteredChecklists(MultiValueMap<String, String> filters, Pageable pageable) {

        Page<Checklist> checklists;

        if (filters.containsKey("enable")) {
            Boolean enableFilter = Boolean.parseBoolean(filters.getFirst("enable"));

            if (enableFilter) {
                Specification<Checklist> specification = ChecklistFilterSpecification.filterActiveChecklists(filters);
                checklists = checklistRepository.findAll(specification, pageable);
            } else {
                Specification<Checklist> specification = ChecklistFilterSpecification.filterInactiveChecklists(filters);
                checklists = checklistRepository.findAll(specification, pageable);
            }
        } else {
            Specification<Checklist> specification = ChecklistFilterSpecification.filterByFields(filters);
            checklists = checklistRepository.findAll(specification, pageable);
        }

        return checklists.map(mapper::toResponse);
    }

    @Transactional
    public ChecklistFullDTO duplicateChecklist(Long checklistId) {
        Checklist oldChecklist = getChecklistById(checklistId);

        forbidIfApprover(oldChecklist);

        Checklist newChecklist = createBaseDuplicatedChecklist(oldChecklist);

        newChecklist.setDuplicate(true);
        newChecklist.setTemplateName(generateDuplicateName(oldChecklist.getTemplateName()));
        newChecklist.setIsDefaultTemplate(false);

        checklistRepository.save(newChecklist);

        return mapper.toChecklistFullDTO(newChecklist);
    }

    @Transactional
    public ChecklistResponseDTO pendingChecklist(Long checklistId) {
        Checklist checklist = getChecklistById(checklistId);

        forbidIfApprover(checklist);

        Flow flow = checklist.getFlow();

        if (flow == null) {
            throw new ResourceNotFoundException("Checklist com ID " + checklistId + " não possui fluxo de aprovação associado.");
        }

        userReviewChecklistService.createUserReviewChecklist(checklist);

        sendStateMachineEvent(checklist, ChecklistChangeState.PENDING);
        eventPublisher.publishEvent(new ChecklistPendingEvent(checklist.getId()));

        return ChecklistResponseDTO.fromEntity(checklist);
    }

    @Transactional
    protected void approveChecklist(Long checklistId) {
        Checklist checklist = getChecklistById(checklistId);

        sendStateMachineEvent(checklist, ChecklistChangeState.APPROVE);

        eventPublisher.publishEvent(new ChecklistApprovedEvent(checklist));

        disableNotificationLinks(checklist, ChecklistChangeState.APPROVE.name());
    }

    @Transactional
    protected void rejectChecklist(Long checklistId) {
        Checklist checklist = getChecklistById(checklistId);

        sendStateMachineEvent(checklist, ChecklistChangeState.REJECTED);
        disableNotificationLinks(checklist, ChecklistChangeState.REJECTED.name());
    }

    @Async
    protected void disableNotificationLinks(Checklist checklist, String status) {
        List<UserReviewChecklist> reviews = userReviewChecklistService.getAllUsersReviewChecklistByFlowAndChecklist(checklist);

        List<String> registrations = reviews.stream()
                .flatMap(review -> {
                    Stream<String> main = Stream.of(review.getUser().getRegistrationNumber());
                    Stream<String> substitute = review.getTemporaryRegistration() != null
                            ? Stream.of(review.getTemporaryRegistration().getUser().getRegistrationNumber())
                            : Stream.empty();
                    return Stream.concat(main, substitute);
                })
                .collect(Collectors.toList());

        checklistNotificationService.invalidateLinksForUsers(registrations, checklist.getId(), status);
    }

    @Transactional
    public void updateObservation(Long id, String observation) {
        Checklist checklist = getChecklistById(id);
        forbidIfApprover(checklist);
        checklist.setObservation(observation);
    }

    @Transactional
    public CommentsItensResponseDTO addCommentToChecklistItem(Long checklistItemId, String comment) {
        ChecklistItens checklistItens = itensChecklistRepository.findById(checklistItemId)
                .orElseThrow(() -> new EntityNotFoundException("ChecklistItens com ID " + checklistItemId + " não encontrado."));

        String registrationNumber = getCurrentRegistrationNumber();
        String createdByName = employeeRepository.findById(registrationNumber)
                .map(Employee::getFullName)
                .orElse(registrationNumber);

        ChecklistCommentsItens commentsItens = ChecklistCommentsItens.builder()
                .checklistItens(checklistItens)
                .comment(comment)
                .createdByName(createdByName)
                .build();

        ChecklistCommentsItens saved = commentsItensRepository.save(commentsItens);
        return toCommentsResponseDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentsItensResponseDTO> getCommentsByChecklistItem(Long checklistItemId) {
        if (!itensChecklistRepository.existsById(checklistItemId)) {
            throw new EntityNotFoundException("ChecklistItens com ID " + checklistItemId + " não encontrado.");
        }
        return commentsItensRepository.findByChecklistItensIdOrderByCreatedAtAsc(checklistItemId)
                .stream()
                .map(this::toCommentsResponseDTO)
                .toList();
    }

    @Transactional
    public void deleteComment(Long commentId) {
        ChecklistCommentsItens comment = commentsItensRepository.findById(commentId)
                .orElseThrow(() -> new EntityNotFoundException("Comentário com ID " + commentId + " não encontrado."));
        commentsItensRepository.delete(comment);
    }

    @Transactional
    public void deleteCommentsByChecklistItem(Long checklistItemId) {
        List<ChecklistCommentsItens> comments = commentsItensRepository.findByChecklistItensIdOrderByCreatedAtAsc(checklistItemId);
        if (!comments.isEmpty()) {
            commentsItensRepository.deleteAll(comments);
        }
    }

    private CommentsItensResponseDTO toCommentsResponseDTO(ChecklistCommentsItens entity) {
        return CommentsItensResponseDTO.builder()
                .id(entity.getId())
                .comment(entity.getComment())
                .createdBy(entity.getCreatedBy())
                .createdByName(entity.getCreatedByName())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private String getCurrentRegistrationNumber() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        return auth.getName();
    }

    @Transactional
    public ChecklistResponseDTO updateTemplateName(ChecklistPartialUpdateDTO dto) {
        Checklist checklist = getChecklistById(dto.getChecklistId());
        forbidIfApprover(checklist);

        Optional<Checklist> existing = checklistRepository.findByTemplateName(dto.getTemplateName());
        if (existing.isPresent() && !existing.get().getId().equals(dto.getChecklistId())) {
            throw new ResourceAlreadyExistsException("Já existe um checklist com esse nome de template");
        }

        checklist.setTemplateName(dto.getTemplateName());

        checklistRepository.save(checklist);

        return mapper.toResponse(checklist);
    }

    public Checklist getChecklistById(Long id) {
        return checklistRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Checklist not found for id: " + id));
    }

    @Transactional
    public void removeItemToChecklist(Checklist checklist, ChecklistItens checklistItens) {
        checklist.getChecklistItens().remove(checklistItens);
        checklistRepository.save(checklist);
        sendStateMachineEvent(checklist, ChecklistChangeState.DRAFT);
    }

    /**
     * Atalho para a criação de um novo item: como o item recém-criado ainda não tem nenhum
     * requisito (é sempre adicionado depois, via endpoint próprio), seu término é o seu próprio
     * activityTime — logo ele só pode aumentar ou manter o total do checklist, nunca reduzi-lo.
     * Evita percorrer todos os itens do checklist a cada criação.
     */
    @Transactional
    public void growTotalTimeForNewItem(Checklist checklist, LocalTime newItemActivityTime) {
        LocalTime currentTotalTime = checklist.getTotalTime() != null ? checklist.getTotalTime() : LocalTime.MIN;
        LocalTime candidate = newItemActivityTime != null ? newItemActivityTime : LocalTime.MIN;

        if (candidate.isAfter(currentTotalTime)) {
            checklist.setTotalTime(candidate);
            checklistRepository.save(checklist);
        }
    }

    /**
     * Recalcula o tempo total estimado do checklist como o caminho mais longo (critical path)
     * entre os itens: uma atividade sem requisito termina no seu próprio tempo; uma atividade
     * com requisitos só inicia após a conclusão do requisito mais demorado (máximo, não soma
     * de todos), terminando em início + tempo próprio. O total do checklist é o maior término
     * entre todas as atividades.
     */
    @Transactional
    public void recalculateTotalTime(Checklist checklist) {
        List<ChecklistItens> items = itensChecklistRepository.findAllByChecklist_Id(checklist.getId());

        Map<Long, LocalTime> endTimeByItemId = new HashMap<>();
        LocalTime total = LocalTime.MIN;

        for (ChecklistItens item : items) {
            LocalTime endTime = resolveEndTime(item, endTimeByItemId, new HashSet<>());
            if (endTime.isAfter(total)) {
                total = endTime;
            }
        }

        checklist.setTotalTime(total);
        checklistRepository.save(checklist);
    }

    private LocalTime resolveEndTime(ChecklistItens item, Map<Long, LocalTime> endTimeByItemId, Set<Long> visiting) {
        LocalTime memoized = endTimeByItemId.get(item.getId());
        if (memoized != null) {
            return memoized;
        }

        LocalTime activityTime = item.getActivityTime() != null ? item.getActivityTime() : LocalTime.MIN;
        Set<Requirements> requirements = item.getDependentRequirements();

        LocalTime endTime = activityTime;
        if (requirements != null && !requirements.isEmpty() && visiting.add(item.getId())) {
            LocalTime latestRequiredEndTime = LocalTime.MIN;
            for (Requirements requirement : requirements) {
                LocalTime requiredEndTime = resolveEndTime(requirement.getRequiredChecklistItem(), endTimeByItemId, visiting);
                if (requiredEndTime.isAfter(latestRequiredEndTime)) {
                    latestRequiredEndTime = requiredEndTime;
                }
            }
            endTime = latestRequiredEndTime.plusHours(activityTime.getHour())
                    .plusMinutes(activityTime.getMinute())
                    .plusSeconds(activityTime.getSecond());
            visiting.remove(item.getId());
        }

        endTimeByItemId.put(item.getId(), endTime);
        return endTime;
    }

    @Transactional(readOnly = true)
    public List<String> getDistinctPartNumbers() {
        return bomRepository.findDistinctPartNumbers();
    }

    @Transactional(readOnly = true)
    public List<String> getDistinctTemplateNames(boolean enable) {
        return checklistRepository.findDistinctTemplateNames(enable);
    }

    public void forbidIfApprover(Checklist checklist) {
        User currentUser = User.getLoggedUser();
        if (userReviewChecklistService.isUserApproverInFlow(checklist, currentUser)) {
            throw new ForbiddenOperationException("Usuários do fluxo de aprovação não podem realizar esta operação no checklist.");
        }
    }
}