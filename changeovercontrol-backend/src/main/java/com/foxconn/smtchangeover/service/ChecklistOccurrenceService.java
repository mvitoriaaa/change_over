package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceRequestDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.enums.WebsocketTopics;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.mapper.ChecklistOccurrenceMapper;
import com.foxconn.smtchangeover.model.ChecklistOccurrence;
import com.foxconn.smtchangeover.model.ChecklistOperationResult;
import com.foxconn.smtchangeover.model.ChecklistOperationResultOperator;
import com.foxconn.smtchangeover.model.Employee;
import com.foxconn.smtchangeover.repository.ChecklistOccurrenceRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultOperatorRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultRepository;
import com.foxconn.smtchangeover.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistOccurrenceService {

    private final ChecklistOccurrenceRepository checklistOccurrenceRepository;
    private final ChecklistOperationResultRepository checklistOperationResultRepository;
    private final ChecklistOperationResultOperatorRepository operatorRepository;
    private final EmployeeRepository employeeRepository;
    private final ChecklistOccurrenceMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final AnalyticsApiClient analyticsApiClient;

    @Transactional
    public ChecklistOccurrenceResponseDTO create(ChecklistOccurrenceRequestDTO dto) {
        ChecklistOperationResult result = checklistOperationResultRepository.findById(dto.getChecklistOperationResultId())
                .orElseThrow(() -> new EntityNotFoundException("ChecklistOperationResult não encontrado com ID: " + dto.getChecklistOperationResultId()));

        ChecklistOccurrence entity = mapper.toEntity(dto);
        entity.setChecklistOperationResult(result);

        ChecklistOccurrence savedEntity = checklistOccurrenceRepository.save(entity);

        Employee employee = employeeRepository.findById(savedEntity.getCreatedBy()).orElse(null);
        operatorRepository.save(ChecklistOperationResultOperator.builder()
                .action("REPORT")
                .time(LocalDateTime.now())
                .operatorId(savedEntity.getCreatedBy())
                .operatorName(employee != null ? employee.getFullName() : null)
                .checklistResult(result)
                .build());

        analyticsApiClient.callAndUpdateOccurrence(savedEntity.getId(), dto);

        ChecklistOccurrenceResponseDTO response = mapper.toResponse(savedEntity);
        response.setOperatorName(employee != null ? employee.getFullName() : null);
        messagingTemplate.convertAndSend(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED.getTopic(), response);
        return response;
    }

    @Transactional(readOnly = true)
    public long countByChecklistOperationId(Long checklistOperationId) {
        return checklistOccurrenceRepository.countByChecklistOperationResultChecklistOperationId(checklistOperationId);
    }

    @Transactional(readOnly = true)
    public ChecklistOccurrenceResponseDTO getById(Long id) {
        ChecklistOccurrence entity = checklistOccurrenceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ChecklistOcurrence não encontrado com ID: " + id));

        return mapper.toResponse(entity);
    }

    @Transactional
    public ChecklistOccurrenceResponseDTO update(Long id, ChecklistOccurrenceRequestDTO dto) {
        ChecklistOccurrence entity = checklistOccurrenceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ChecklistOccurrence não encontrado com ID: " + id));

        if (!entity.getChecklistOperationResult().getId().equals(dto.getChecklistOperationResultId())) {
            ChecklistOperationResult result = checklistOperationResultRepository.findById(dto.getChecklistOperationResultId())
                    .orElseThrow(() -> new EntityNotFoundException("ChecklistOperationResult não encontrado com ID: " + dto.getChecklistOperationResultId()));
            entity.setChecklistOperationResult(result);
        }

        mapper.updateEntityFromDto(dto, entity);

        ChecklistOccurrence savedEntity = checklistOccurrenceRepository.save(entity);

        analyticsApiClient.callAndUpdateOccurrence(savedEntity.getId(), dto);

        return mapper.toResponse(savedEntity);
    }

    @Transactional(readOnly = true)
    public List<ChecklistOccurrenceResponseDTO> getAllByChecklistOperationId(Long operationId) {
        return checklistOccurrenceRepository.findAllByChecklistOperationResultChecklistOperationId(operationId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public void delete(Long id) {
        ChecklistOccurrence entity = checklistOccurrenceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ChecklistOccurrence não encontrado com ID: " + id));

        checklistOccurrenceRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public Page<ChecklistOccurrenceResponseDTO> getAllByChecklistOperationResultId(Long checklistOperationResultId, Pageable pageable) {
        if (!checklistOperationResultRepository.existsById(checklistOperationResultId)) {
            throw new EntityNotFoundException("ChecklistOperationResult não encontrado com ID: " + checklistOperationResultId);
        }
        return checklistOccurrenceRepository.findAllByChecklistOperationResultId(checklistOperationResultId, pageable)
                .map(mapper::toResponse);
    }
}