package com.foxconn.smtchangeover.dto.checklist;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.PostDTO;
import lombok.Builder;
import lombok.Data;

import java.time.LocalTime;
import java.util.List;

@Data
@Builder
public class ChecklistFullDTO {
    private Long id;
    private String productName;
    private String templateName;
    private boolean isDefaultTemplate;
    private boolean enable;
    private String status;
    private String observation;
    private LocalTime totalTime;
    private Long version;
    private List<ChecklistItemDTO> itensChecklist;

    @Data
    @Builder
    public static class ChecklistItemDTO {
        private Long id;
        private String description;
        private Long position;
        private LocalTime activityTime;
        private PostDTO post;
        private DepartmentDTO department;
        private List<ResourceItemDTO> resourceItems;
        private List<SubItemDTO> subItens;
        private List<RequiredDTO> requirements; // Campo novo para critérios relacionados ao item
    }

    @Data
    @Builder
    public static class RequiredDTO {
        private Long idItem;
        private String description;
    }

    @Data
    @Builder
    public static class ResourceItemDTO {
        private Long id;
        private Long resourceId;
        private Integer quantity;
    }

    @Data
    @Builder
    public static class SubItemDTO { // Atualizado para incluir mais campos
        private Long id;
        private String description;
    }

}

