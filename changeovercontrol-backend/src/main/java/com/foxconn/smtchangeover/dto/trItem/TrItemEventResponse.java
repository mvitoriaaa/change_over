package com.foxconn.smtchangeover.dto.trItem;

import com.foxconn.smtchangeover.event.emit.tr.TrEvent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrItemEventResponse {
    TrItemResponse trItem;
    String message;

    public static TrItemEventResponse fromEvent(TrEvent event) {
        return TrItemEventResponse.builder()
                .trItem(TrItemResponse.fromEntity(event.trItem()))
                .message(event.message())
                .build();
    }
}