package com.foxconn.smtchangeover.dto.resource;

import com.foxconn.smtchangeover.enums.ResourceCategory;
import com.foxconn.smtchangeover.model.Resource;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ResourceResponseDTO {

    private Long id;
    private String description;
    private ResourceCategory category;
    private boolean enable;
    private LocalDateTime createdAt;

    public static ResourceResponseDTO fromEntity(Resource resource) {
        ResourceResponseDTO dto = new ResourceResponseDTO();
        dto.setId(resource.getId());
        dto.setDescription(resource.getDescription());
        dto.setCategory(resource.getCategory());
        dto.setEnable(resource.isEnable());
        dto.setCreatedAt(resource.getCreatedAt());
        return dto;
    }
}

