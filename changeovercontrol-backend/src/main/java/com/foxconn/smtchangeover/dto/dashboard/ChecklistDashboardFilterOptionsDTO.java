package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class ChecklistDashboardFilterOptionsDTO {

    @Value
    @Builder
    public static class DepartmentOption {
        Long id;
        String name;
    }

    List<DepartmentOption> departments;
    List<String> smtLines;
    List<String> partNumbers;
}
