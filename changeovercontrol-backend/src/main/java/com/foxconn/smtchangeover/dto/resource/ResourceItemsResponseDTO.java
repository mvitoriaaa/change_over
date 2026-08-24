package com.foxconn.smtchangeover.dto.resource;

import com.foxconn.smtchangeover.model.ResourceItems;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResourceItemsResponseDTO {

    private Long id;
    private Long resourceId;
    private Long checklistItensId;
    private Integer quantity;
    private String description;

    public static ResourceItemsResponseDTO fromEntity(ResourceItems resourceItems, String description) {
        ResourceItemsResponseDTO dto = new ResourceItemsResponseDTO();
        dto.setId(resourceItems.getId());
        dto.setResourceId(resourceItems.getResource().getId());
        dto.setChecklistItensId(resourceItems.getChecklistItens().getId());
        dto.setQuantity(resourceItems.getQuantity());
        dto.setDescription(description);
        return dto;
    }

    public static ResourceItemsResponseDTO fromEntity(ResourceItems resourceItems) {
        if (resourceItems == null) {
            return null;
        }

        return ResourceItemsResponseDTO.builder()
                .id(resourceItems.getId())
                .resourceId(resourceItems.getResource().getId())
                .checklistItensId(resourceItems.getChecklistItens().getId())
                .quantity(resourceItems.getQuantity())
                .description(resourceItems.getResource().getDescription())
                .build();
    }
}