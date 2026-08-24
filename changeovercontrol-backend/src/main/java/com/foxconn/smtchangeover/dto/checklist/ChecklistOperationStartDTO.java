package com.foxconn.smtchangeover.dto.checklist;

import lombok.Data;

@Data
public class ChecklistOperationStartDTO {
    private Long idChecklistOperation;
    private String linhaSmt;

    public ChecklistOperationStartDTO(Long idChecklistOperation, String linhaSmt) {
        this.idChecklistOperation = idChecklistOperation;
        this.linhaSmt = linhaSmt;
    }
}

