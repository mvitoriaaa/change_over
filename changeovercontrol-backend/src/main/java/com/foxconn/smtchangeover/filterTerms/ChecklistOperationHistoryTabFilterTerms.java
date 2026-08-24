package com.foxconn.smtchangeover.filterTerms;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ChecklistOperationHistoryTabFilterTerms(
        @Schema(
                description = "Part Numbers para serem filtrados",
                example = "ABC123,DEF456",
                implementation = List.class
        )
        List<String> partNumbers,

        @Schema(
                description = "Linhas SMT para serem filtradas",
                example = "MAO74,MAO01",
                implementation = List.class
        )
        List<String> smtLines,

        @Schema(
                description = "Palavra-chave para busca geral",
                example = "MAO74",
                implementation = String.class
        )
        String keyword
) {
}