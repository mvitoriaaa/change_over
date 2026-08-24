package com.foxconn.smtchangeover.dto.register.lineSmt;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.model.LineSmt;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LineSmtRequestDTO {
    
    @JsonProperty("name")
    @NotBlank(message = "Name is required")
    private String name;
    
    @JsonProperty("description")
    @NotBlank(message = "Description is required")
    private String description;

    public LineSmt toEntity() {
        return LineSmt.builder()
                .name(this.name)
                .description(this.description)
                .build();
    }
}
