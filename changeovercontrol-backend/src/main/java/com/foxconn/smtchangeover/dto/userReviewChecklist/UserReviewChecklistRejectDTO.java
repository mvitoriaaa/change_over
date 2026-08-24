package com.foxconn.smtchangeover.dto.userReviewChecklist;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserReviewChecklistRejectDTO {
    @NonNull
    private Long checklistId;

    private String justification;
}