package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.DepartmentSummaryDTO;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DepartmentSummaryService {

    public List<DepartmentSummaryDTO> buildSummary(
            ChecklistOperationWithItemsResponseDTO dto
    ) {

        return dto.getChecklist()
                .getItensChecklist()
                .stream()
                .collect(Collectors.groupingBy(
                        item -> item.getDepartment().getName()
                ))
                .entrySet()
                .stream()
                .map(entry -> {

                    String department = entry.getKey();

                    long total = entry.getValue().size();

                    long completed = entry.getValue().stream()
                            .filter(item -> dto.getResults().stream()
                                    .anyMatch(result ->
                                            result.getChecklistItem() != null
                                                    && result.getChecklistItem().getId().equals(item.getId())
                                                    && result.getValue() != null
                                    ))
                            .count();

                    long pending = total - completed;

                    double percentage = total > 0
                            ? (completed * 100.0) / total
                            : 0.0;

                    return DepartmentSummaryDTO.builder()
                            .department(department)
                            .total(total)
                            .completed(completed)
                            .pending(pending)
                            .percentage(percentage)
                            .build();
                })
                .toList();
    }


    public List<DepartmentSummaryDTO> buildSummary(
            ChecklistOperation operation
    ) {

        return operation.getChecklist()
                .getChecklistItens()
                .stream()
                .collect(Collectors.groupingBy(
                        item -> item.getDepartment().getName()
                ))
                .entrySet()
                .stream()
                .map(entry -> {

                    String department = entry.getKey();

                    long total = entry.getValue().size();

                    long completed = entry.getValue().stream()
                            .filter(item -> operation.getResults().stream()
                                    .anyMatch(result ->
                                            result.getChecklistItem() != null
                                                    && result.getChecklistItem().getId().equals(item.getId())
                                                    && result.getValue() != null
                                    ))
                            .count();

                    long pending = total - completed;

                    double percentage = total > 0
                            ? (completed * 100.0) / total
                            : 0.0;

                    return DepartmentSummaryDTO.builder()
                            .department(department)
                            .total(total)
                            .completed(completed)
                            .pending(pending)
                            .percentage(percentage)
                            .build();
                })
                .toList();
    }
}