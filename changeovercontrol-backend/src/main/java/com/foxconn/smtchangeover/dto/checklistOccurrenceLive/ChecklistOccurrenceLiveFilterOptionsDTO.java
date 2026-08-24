package com.foxconn.smtchangeover.dto.checklistOccurrenceLive;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class ChecklistOccurrenceLiveFilterOptionsDTO {
    List<String> woSapNumbers;
    List<String> smtLines;
    List<String> partNumbers;
}
