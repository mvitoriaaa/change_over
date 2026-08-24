package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChecklistOperationResultAutorDTO {
    @NotBlank(message = "OperatorId não pode ter valor vazio")
    private String operatorId;

    @NotBlank(message = "OperatorName não pode ter valor vazio")
    private String operatorName;

    @NotNull
    private List<Long> operatorDepartmentIds;

}