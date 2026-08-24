package com.foxconn.smtchangeover.dto.checklist;

import com.foxconn.smtchangeover.model.SubItens;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class SubItensResponseDTO {
    private Long id;
    private String description;


    public static SubItensResponseDTO fromEntity(SubItens subItens) {
        if (subItens == null) {
            return null;
        }

        return SubItensResponseDTO.builder()
                .id(subItens.getId())
                .description(subItens.getDescription())
                .build();
    }
}