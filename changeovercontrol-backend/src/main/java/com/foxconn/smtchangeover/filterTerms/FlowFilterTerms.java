package com.foxconn.smtchangeover.filterTerms;

import io.swagger.v3.oas.annotations.media.Schema;

public record FlowFilterTerms(
        @Schema()
        String enabled,

        @Schema()
        String useTo,

        @Schema()
        String excludeUseTo,

        @Schema
        String departments,

        @Schema(
                description = "Palavra-chave para busca geral",
                example = "MAO74",
                implementation = String.class
        )
        String keyword
) {
}