package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.SubItemRequestDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.SubItens;
import com.foxconn.smtchangeover.repository.SubItensRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubItemService {
    private final SubItensRepository subItensRepository;

    public SubItens getSubItemById(Long subItemId) {
        return subItensRepository.findById(subItemId)
                .orElseThrow(() -> new EntityNotFoundException("SubItem não encontrado: " + subItemId));
    }

    public List<SubItens> getAllSubItemByChecklistItemId(Long checklistItemId) {
        return subItensRepository.findAllByChecklistItens_Id(checklistItemId);
    }

    @Transactional
    public SubItens createSubItem(ChecklistItens checklistItens, SubItemRequestDTO requestDTO) {
        return subItensRepository.save(
                SubItens.builder()
                        .checklistItens(checklistItens)
                        .description(requestDTO.getDescription())
                        .build()
        );
    }

    @Transactional
    public void deleteSubItem(Long checklistItemId, Long subItemId) {
        SubItens subItem = subItensRepository.findByIdAndChecklistItens_Id(subItemId, checklistItemId)
                .orElseThrow(() -> new EntityNotFoundException("SubItem não encontrado com ID: " + subItemId));

        subItensRepository.delete(subItem);
    }

    @Transactional
    public void copySubItems(Map<Long, ChecklistItens> itemMap) {
        List<SubItens> allNewSubItens = new ArrayList<>();

        itemMap.forEach((oldChecklistItemId, newChecklistItem) -> {

            List<SubItens> oldSubItens =  getAllSubItemByChecklistItemId(oldChecklistItemId);

            oldSubItens.forEach(
                    oldSubItem -> {
                        SubItens newSubItem = SubItens.builder()
                                .description(oldSubItem.getDescription())
                                .checklistItens(newChecklistItem)
                                .build();

                        allNewSubItens.add(newSubItem);
                        newChecklistItem.getSubItens().add(newSubItem);
                    });
        });

        subItensRepository.saveAll(allNewSubItens);
    }
}