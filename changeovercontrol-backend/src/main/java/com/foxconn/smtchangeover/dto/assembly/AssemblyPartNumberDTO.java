package com.foxconn.smtchangeover.dto.assembly;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssemblyPartNumberDTO {
    private String partNumber;
}