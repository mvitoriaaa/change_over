package com.foxconn.smtchangeover.dto.dashboard;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class ChecklistDashboardPdfRequestDTO {
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private List<Long> departmentIds;
    private List<String> smtLines;
    private List<String> partNumbers;
    private String sortBy = "MOST_DELAYED";
    private List<String> rankBy;
    private double standardDurationHours = 4;
    /** Modo do gráfico exibido no dashboard no momento da geração — "time" ou "count". */
    private String chartMode = "time";
}
