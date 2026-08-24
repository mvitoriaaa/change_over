package com.foxconn.smtchangeover.records;

import java.util.List;

public record ChecklistOccurrenceLiveFilterParams(
        List<String> woSapNumbers,
        List<String> smtLines,
        List<String> partNumbers,
        Boolean technique
) {
    public boolean hasAnyFilter() {
        return (woSapNumbers != null && !woSapNumbers.isEmpty())
                || (smtLines != null && !smtLines.isEmpty())
                || (partNumbers != null && !partNumbers.isEmpty());
    }
}
