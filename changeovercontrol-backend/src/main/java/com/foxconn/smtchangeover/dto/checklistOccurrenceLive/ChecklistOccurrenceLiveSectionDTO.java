package com.foxconn.smtchangeover.dto.checklistOccurrenceLive;

import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class ChecklistOccurrenceLiveSectionDTO {
    String sectionType;
    String sectionKey;
    Long checklistOperationId;
    String woSapNumber;
    String smtLine;
    String partNumber;
    CheckListOperationStatus status;
    List<ChecklistOccurrenceResponseDTO> occurrences;
}
