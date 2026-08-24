package com.foxconn.smtchangeover.dto.register.lineSmt;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.model.LineSmt;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineSmtResponseDTO {
    private Long id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    public static LineSmtResponseDTO fromEntity(LineSmt lineSmt) {
        if (lineSmt == null) {
            return null;
        }

        return LineSmtResponseDTO.builder()
                .id(lineSmt.getId())
                .name(lineSmt.getName())
                .description(lineSmt.getDescription())
                .build();
    }
}