package com.foxconn.smtchangeover.dto.checklist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentSummaryDTO {
    private String department;
    private Long total;
    private Long completed;
    private Long pending;
    private Double percentage;
}
