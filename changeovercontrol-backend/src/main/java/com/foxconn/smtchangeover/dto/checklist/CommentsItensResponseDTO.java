package com.foxconn.smtchangeover.dto.checklist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Builder
public class CommentsItensResponseDTO {

    private Long id;
    private String comment;
    private String createdBy;
    private String createdByName;
    private LocalDateTime createdAt;
}
