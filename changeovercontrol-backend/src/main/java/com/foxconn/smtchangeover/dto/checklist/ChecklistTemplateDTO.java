package com.foxconn.smtchangeover.dto.checklist;


import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ChecklistTemplateDTO {

    private Long id;
    private String partNumber;
    private Long linha_smt_id;
    private String status;
    private List<Long> checklistIds;

}
