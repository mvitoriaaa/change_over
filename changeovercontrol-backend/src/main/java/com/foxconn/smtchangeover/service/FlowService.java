package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.UseToDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.dto.UserResponsibilityDTO;
import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import com.foxconn.smtchangeover.history.FlowHistoryService;
import com.foxconn.smtchangeover.mapper.FlowMapper;
import com.foxconn.smtchangeover.mapper.UserRegistrationMapper;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.FlowSpecification;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.repository.FlowRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlowService {
    private final FlowRepository flowRepository;
    private final UserResgistrationRepository userResgistrationRepository;
    private final UserRepository userRepository;
    private final FlowHistoryService flowHistoryService;
    private final FlowMapper flowMapper;
    private final UserRegistrationMapper registrationMapper;

    public Page<FlowWithDepartmentsAndItemsResponseDTO> getAllFlows(
            Pageable pageable,
            FlowFilterTerms filters
    ) {
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by("title").ascending());
        }

        Page<Flow> approvalFlows = flowRepository.findAll(
                FlowSpecification.withFilters(filters),
                pageable
        );
        return approvalFlows.map(flowMapper::toResponseWithDepartmentsDTO);
    }

    public FlowDTO.ResponseWithItems getFlowWithItensById(Long id) {
        Flow flow = getFlowById(id);

        return flowMapper.toResponseWithItemsDTO(flow);
    }


    @Transactional
    public FlowDTO.ResponseWithItems createFlow(FlowCreateWithItemsRequestDTO request) {
        applyDefaultsForNonAutoScale(request);
        validateChannelSelection(request.getSendEmail(), request.getSendWhatsapp());
        validateWhatsappGroupId(request.getSendWhatsapp(), request.getWhatsappGroupId());

        boolean existsFlowByUseToAndTitle = flowRepository.existsByUseToAndTitle(request.getUseTo(), request.getTitle());

        if (existsFlowByUseToAndTitle) {
            throw new ResourceAlreadyExistsException("A flow with the same 'useTo' and 'title' already exists.");
        }

        if (request.getRegistration() != null && !request.getRegistration().isEmpty()) {
            validateAutoScaleRegistration(
                    request.getUseTo(),
                    request.getSendEmail(),
                    request.getRegistration().size()
            );
            if (!request.getRegistration().isEmpty()) {
                validateNoDuplicateUsers(request.getRegistration().stream()
                        .map(UserRegistrationDTO.Request::getRegistrationNumber)
                        .toList());
                validateNoDuplicatePositions(request.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getPosition)
                        .toList());
                validateNoZeroPosition(request.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getPosition)
                        .toList());
                validateNonNegativeDelayMinutes(request.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getDelayMinutes)
                        .toList());
            }
        }

        Flow flow = flowMapper.toEntity(request);

        flow = flowRepository.save(flow);

        Map<String, User> userDict = new HashMap<>();
        List<UserRegistration> toSave = new ArrayList<>();

        if (request.getRegistration() != null && !request.getRegistration().isEmpty()) {
            for (UserRegistrationDTO.Request requestRegistration : request.getRegistration()) {
                UserRegistration newRegistration = registrationMapper.toEntity(requestRegistration);
                setRelationship(flow, userDict, newRegistration, requestRegistration.getRegistrationNumber());
                toSave.add(newRegistration);
            }
            toSave = userResgistrationRepository.saveAll(toSave);
        }

        flow.setRegistration(toSave);
        return flowMapper.toResponseWithItemsDTO(flow);
    }

    @Transactional
    public FlowDTO.ResponseWithItems updateFlow(FlowUpdateWithItemsRequestDTO updateRequest, Long id) {
        applyDefaultsForNonAutoScale(updateRequest);
        validateChannelSelection(updateRequest.getSendEmail(), updateRequest.getSendWhatsapp());
        validateWhatsappGroupId(updateRequest.getSendWhatsapp(), updateRequest.getWhatsappGroupId());

        if (updateRequest.getRegistration() != null && !updateRequest.getRegistration().isEmpty()) {
            validateAutoScaleRegistration(
                    updateRequest.getUseTo(),
                    updateRequest.getSendEmail(),
                    updateRequest.getRegistration().size()
            );
            if (!updateRequest.getRegistration().isEmpty()) {
                validateNoDuplicateUsers(updateRequest.getRegistration().stream()
                        .map(UserRegistrationDTO.Update::getRegistrationNumber)
                        .toList());
                validateNoDuplicatePositions(updateRequest.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getPosition)
                        .toList());
                validateNoZeroPosition(updateRequest.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getPosition)
                        .toList());
                validateNonNegativeDelayMinutes(updateRequest.getRegistration().stream()
                        .map(UserRegistrationDTO.Base::getDelayMinutes)
                        .toList());
            }
        }

        Flow flow = flowRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval Flow not found for ID: " + id));

        if (flowRepository.existsByTitleAndUseToAndIdNot(
                updateRequest.getTitle(),
                updateRequest.getUseTo() != null ? updateRequest.getUseTo() : flow.getUseTo(),
                id
        )) {
            throw new ResourceAlreadyExistsException("Flow title already exists with the same name.");
        }

        flowMapper.updateEntityFromDto(updateRequest, flow);

        Map<Long, UserRegistration> registrationMap = flow.getRegistration()
                .stream().collect(Collectors.toMap(
                        UserRegistration::getId,
                        Function.identity()
                ));

        Map<String, User> userDict = new HashMap<>();
        List<UserRegistration> finalRegistrations = new ArrayList<>();
        if (updateRequest.getRegistration() != null) {
            for (UserRegistrationDTO.Update dto : updateRequest.getRegistration()) {
                UserRegistration entity = registrationMap.get(dto.getId());
                if (entity == null) {
                    entity = registrationMapper.toEntity(dto);
                    setRelationship(flow, userDict, entity, dto.getRegistrationNumber());
                } else {
                    registrationMapper.updateEntityFromDto(dto, entity);
                    if (!entity.getUser().getUsername().equals(dto.getRegistrationNumber())) {
                        setRelationship(flow, userDict, entity, dto.getRegistrationNumber());
                    }
                }
                finalRegistrations.add(entity);
            }
        }

        List<Long> toDeleteIds = getToDeleteIds(flow.getRegistration(), updateRequest.getRegistration());
        flow.getRegistration().clear();
        flow.getRegistration().addAll(finalRegistrations);
        userResgistrationRepository.saveAll(flow.getRegistration()
                .stream().filter(registration -> registration.getId() == null).toList());
        flow = flowRepository.save(flow);
        userResgistrationRepository.deleteAllById(toDeleteIds);
        return flowMapper.toResponseWithItemsDTO(flow);
    }

    private List<Long> getToDeleteIds(List<UserRegistration> dbRegistration, List<UserRegistrationDTO.Update> dtoRegistration) {
        if (dtoRegistration == null) {
            // If DTO registration is null, delete all existing registrations
            return dbRegistration.stream()
                    .map(UserRegistration::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }

        Set<Long> idsDTO = dtoRegistration.stream()
                .map(UserRegistrationDTO.Update::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // IDs that exist in database but not in the DTO
        return dbRegistration.stream()
                .map(UserRegistration::getId)
                .filter(Objects::nonNull)
                .filter(id -> !idsDTO.contains(id))
                .collect(Collectors.toList());
    }


    private void setRelationship(
            Flow flow,
            Map<String, User> userDict,
            UserRegistration entity,
            String registrationNumber
    ) {
        User user = userDict.get(registrationNumber);
        if (user == null) {
            user = userRepository.findById(registrationNumber)
                    .orElseThrow(() -> new EntityNotFoundException("User not found for ID: " + registrationNumber));
            userDict.put(registrationNumber, user);
        }
        entity.setUser(user);
        entity.setFlow(flow);
    }


    public List<UseToDTO> getAllUseTo(Boolean isChecklist) {
        if (isChecklist) {
            return Arrays.stream(UseToEnum.values())
                    .filter(useTo -> useTo != UseToEnum.AUTO_SCALE)
                    .map((useTo) -> new UseToDTO(useTo.name(), useTo.getDescription())).toList();
        }

        return List.of(
                UseToDTO.builder()
                        .value(UseToEnum.AUTO_SCALE.name())
                        .description(UseToEnum.AUTO_SCALE.getDescription())
                        .build()
        );
    }

    public List<UserResponsibilityDTO> getAllResponsibility(Boolean isChecklist) {
        if (isChecklist) {
            return List.of(
                    UserResponsibilityDTO.builder()
                            .value(UserResponsibility.APPROVE.name())
                            .description(UserResponsibility.APPROVE.getDescription()).build(),
                    UserResponsibilityDTO.builder()
                            .value(UserResponsibility.OBSERVER.name())
                            .description(UserResponsibility.OBSERVER.getDescription()).build()
            );
        }

        return Arrays.stream(UserResponsibility.values())
                .filter(responsibility -> responsibility != UserResponsibility.APPROVE)
                .map((responsibility) -> new UserResponsibilityDTO(
                        responsibility.name(),
                        responsibility.getDescription())
                ).toList();
    }

    public void deleteFlow(Long id) {
        Flow flow = flowRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval Flow not found for ID: " + id));

        flowRepository.delete(flow);
    }

    public Flow getFlowById(Long id) {
        return flowRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Approval Flow not found for ID: " + id));
    }

    private void validateNoZeroPosition(List<Integer> positions) {
        boolean hasZero = positions.stream().anyMatch(p -> p != null && p <= 0);
        if (hasZero) {
            throw new IllegalStateException("Position must be greater than 0 or null.");
        }
    }

    private void validateNonNegativeDelayMinutes(List<Integer> delays) {
        boolean hasNegative = delays.stream().anyMatch(d -> d != null && d < 0);
        if (hasNegative) {
            throw new IllegalStateException("Delay minutes must be 0 or greater.");
        }
    }

    private void validateNoDuplicateUsers(List<String> registrationNumbers) {
        Set<String> seen = new HashSet<>();
        for (String number : registrationNumbers) {
            if (number != null && !seen.add(number)) {
                throw new IllegalStateException(
                        "User " + number + " cannot be added to the flow more than once.");
            }
        }
    }

    private void validateNoDuplicatePositions(List<Integer> positions) {
        Set<Integer> seen = new HashSet<>();
        for (Integer position : positions) {
            if (position != null && !seen.add(position)) {
                throw new IllegalArgumentException(
                        "Position " + position + " is duplicated. Each registration must have a unique position.");
            }
        }
    }

    private void applyDefaultsForNonAutoScale(FlowCreateWithItemsRequestDTO request) {
        if (!UseToEnum.AUTO_SCALE.equals(request.getUseTo())) {
            if (request.getSendEmail() == null) request.setSendEmail(true);
            if (request.getSendWhatsapp() == null) request.setSendWhatsapp(false);
        }
    }

    private void applyDefaultsForNonAutoScale(FlowUpdateWithItemsRequestDTO request) {
        if (!UseToEnum.AUTO_SCALE.equals(request.getUseTo())) {
            if (request.getSendEmail() == null) request.setSendEmail(true);
            if (request.getSendWhatsapp() == null) request.setSendWhatsapp(false);
        }
    }

    private void validateChannelSelection(Boolean sendEmail, Boolean sendWhatsapp) {
        boolean hasEmail = Boolean.TRUE.equals(sendEmail);
        boolean hasWhatsapp = Boolean.TRUE.equals(sendWhatsapp);
        if (!hasEmail && !hasWhatsapp) {
            throw new IllegalArgumentException("Pelo menos um canal de envio (e-mail ou WhatsApp) deve ser selecionado.");
        }
    }

    private void validateAutoScaleRegistration(UseToEnum useTo, Boolean sendEmail, int count) {
        if (UseToEnum.AUTO_SCALE.equals(useTo)
                && Boolean.TRUE.equals(sendEmail)
                && count == 0) {
            throw new IllegalArgumentException("Ao menos um destinatário é obrigatório quando o envio por e-mail está habilitado.");
        }
    }

    private void validateWhatsappGroupId(Boolean isWhatsappEnabled, String whatsappGroupId) {
        boolean isMessagingActive = Boolean.TRUE.equals(isWhatsappEnabled);
        boolean isGroupIdMissing = whatsappGroupId == null || whatsappGroupId.isBlank();

        if (isMessagingActive && isGroupIdMissing) {
            throw new IllegalArgumentException("whatsappGroupId é obrigatório quando mensageria está habilitada.");
        }
    }

    public Page<HistoryDTO> getFlowHistory(Long flowId, Pageable pageable) {
        return flowHistoryService.getFlowHistory(flowId, pageable);
    }
}