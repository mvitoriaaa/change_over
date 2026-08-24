package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChecklistWithItemsResponseDTO {
    private Long id;
    private String productName;
    private String partNumber;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private Boolean enable;
    private String createdBy;
    private LocalDateTime uploadedAt;
    private String type;
    private Long version;
    private String observation;
    private List<ChecklistItensResponseDTO> itensChecklist;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime totalTime;

    private LineSmtResponseDTO lineSmt;
}