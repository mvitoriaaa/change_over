package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ChecklistRequestDetailsDTO<T> {

    @NotNull(message = "Checklist deve ser fornecido.")
    @Valid
    private ChecklistRequestDTO checklist;

    private List<T> itensChecklist;

    @JsonProperty
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private ChecklistApprovalDTO checklistApproval;

    @Data
    @EqualsAndHashCode(callSuper = true)
    @RequiredArgsConstructor
    @SuperBuilder
    public static class ChecklistUpdateDetailsDTO
            extends ChecklistRequestDetailsDTO<ItensChecklistUpdateDTO> {}
}
