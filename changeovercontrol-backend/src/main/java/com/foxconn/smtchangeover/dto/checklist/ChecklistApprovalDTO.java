package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.model.Flow;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChecklistApprovalDTO {

    @JsonProperty("id")
    private Long id;

    @JsonProperty("title")
    private String title;

    public Flow toEntity() {
        return Flow.builder()
                .id(this.id)
                .title(this.title)
                .build();
    }

}

