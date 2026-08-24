package com.foxconn.smtchangeover.dto.checklist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoScaleParticipantDTO {
    private String registrationNumber;
    private String name;
    private String responsibility;
    private Integer delayMinutes;
    private Integer position;
}
