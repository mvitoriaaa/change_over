package com.foxconn.smtchangeover.dto.checklist;

import lombok.Data;

@Data
public class ChecklistPartialUpdateDTO {
    private Long checklistId;
    private String templateName;
}
