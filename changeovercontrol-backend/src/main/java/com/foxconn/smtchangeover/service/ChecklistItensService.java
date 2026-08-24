package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.ChecklistItensResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistUpdateDTO;
import com.foxconn.smtchangeover.mapper.ChecklistItensMapper;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Department;
import com.foxconn.smtchangeover.model.Post;
import com.foxconn.smtchangeover.repository.ChecklistItensRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistItensService {

    private final ChecklistItensRepository checklistItensRepository;
    private final ChecklistItensMapper itemsMapper;

    @Transactional
    public ItensChecklistResponseDTO createItensChecklist(
            ItensChecklistRequestDTO dto,
            Checklist checklist,
            Post post,
            Department department
    ) {
        ChecklistItens itensChecklist = ChecklistItens.builder()
                .checklist(checklist)
                .post(post)
                .position(dto.getPosition())
                .department(department)
                .description(dto.getDescription())
                .activityTime(dto.getActivityTime())
                .build();

        checklistItensRepository.save(itensChecklist);

        return ItensChecklistResponseDTO.builder()
                .id(itensChecklist.getId())
                .checklistName(checklist.getTemplateName())
                .postName(post.getName())
                .departmentName(department.getDescription() != null ? department.getDescription() : department.getName())
                .description(itensChecklist.getDescription())
                .position(itensChecklist.getPosition())
                .activityTime(itensChecklist.getActivityTime())
                .build();
    }

    @Transactional
    public ItensChecklistResponseDTO updateItensChecklist(
            ItensChecklistUpdateDTO dto,
            Post post,
            Department department
    ) {
        ChecklistItens item = getChecklistItemById(dto.getId());

        itemsMapper.updateEntityFromDto(dto, item);

        item.setPost(post);
        item.setDepartment(department);

        ChecklistItens updatedItem = checklistItensRepository.save(item);

        ChecklistItensResponseDTO entityResponseDTO = itemsMapper.toResponse(updatedItem);

        return itemsMapper.toItensChecklistResponse(entityResponseDTO);
    }

    private ChecklistItens copy(ChecklistItens checklistItens) {
        return ChecklistItens.builder()
                .post(checklistItens.getPost())
                .department(checklistItens.getDepartment())
                .description(checklistItens.getDescription())
                .position(checklistItens.getPosition())
                .activityTime(checklistItens.getActivityTime())
                .build();
    }

    @Transactional
    public List<ChecklistItens> checklistItemCopy(
            Checklist oldChecklist,
            Checklist newChecklist,
            Map<Long, ChecklistItens> itemMap
    ) {
        List<ChecklistItens> oldChecklistItensList = getChecklistItemsByChecklistId(oldChecklist.getId());

        List<ChecklistItens> newItems = oldChecklistItensList.stream().map(
                oldChecklistItem -> {
                    ChecklistItens newChecklistItem = copy(oldChecklistItem);
                    newChecklistItem.setChecklist(newChecklist);
                    newChecklistItem.setResourceItems(new HashSet<>());
                    newChecklistItem.setSubItens(new HashSet<>());
                    itemMap.put(oldChecklistItem.getId(), newChecklistItem);
                    return newChecklistItem;
                }
        ).toList();

        return checklistItensRepository.saveAll(newItems);
    }

    @Transactional
    public void deleteChecklistItem(ChecklistItens item) {
        checklistItensRepository.delete(item);
    }

    public ChecklistItens getChecklistItemById(Long id) {
        return checklistItensRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Checklist item not found with ID: " + id));
    }

    public List<ChecklistItens> getChecklistItemsByChecklistId(Long checklistId) {
        return checklistItensRepository.findAllByChecklist_Id(checklistId);
    }

    public LocalTime getActivityTime(Long id) {
        return getChecklistItemById(id).getActivityTime();
    }

}