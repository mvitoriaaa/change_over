package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.model.Checklist;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChecklistRequestDTO {

    @NotBlank(message = "O nome do template é obrigatório")
    private String templateName;

    @JsonProperty("totalTime")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime totalTime = LocalTime.of(0, 0, 0);

    @JsonProperty("observation")
    private String observation;

    public Checklist toEntity() {

        return Checklist.builder()
                .templateName(this.templateName)
                .totalTime(this.totalTime)
                .observation(this.observation)
                .build();
    }
}