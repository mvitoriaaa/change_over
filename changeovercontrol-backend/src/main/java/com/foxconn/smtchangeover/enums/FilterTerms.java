package com.foxconn.smtchangeover.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.util.MultiValueMap;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Getter
@AllArgsConstructor
public enum FilterTerms {
    //   ENUM_NAME      ( URL_KEY (vem do front) , ENTITY_FIELD (vai pro banco) )
    PART_NUMBER("partNumbers", "partNumber"),
    PRIORITY("priorities", "priority"),
    KEY_WORD("keyword", "partNumber"),
    STATUS("statuses", "status"),
    SMT_LINE("smtLines", "smtLine"),

    // Termos Internos (Não devem vir do Front ou não têm chave pública)
    CREATION_FEEDER_LIST("", "uploadedAt"),
    CREATION_BOM("", "uploadedAt"),
    CREATION_TR_ITEM("", "openedAt"),
    CREATION_CHECKLIST_OPERATION("", "createdAt"),
    CREATION_WF("", "openedAt"),
    FEEDER_IMPORT("", "feederImport"),
    CREATION_WORK_ORDER("", "openedAt"),
    CREATION_ASSEMBLY("", "uploadedAt"),
    WORK_ORDER_NUMBER("", "woNumber"),
    WORK_ORDER_SAP_NUMBER("", "woSapNumber"),
    TR_ITEM_NUMBER("", "trNumber");

    private final String filterKey;   // O que vem na URL
    private final String entityField; // O campo na classe Java

    private static final Set<FilterTerms> INTERNAL_KEYS = Set.of(
            CREATION_FEEDER_LIST,
            CREATION_BOM,
            CREATION_TR_ITEM,
            CREATION_WF,
            CREATION_WORK_ORDER,
            CREATION_ASSEMBLY,
            WORK_ORDER_NUMBER,
            WORK_ORDER_SAP_NUMBER,
            TR_ITEM_NUMBER
    );

    private static final Set<String> PAGINATION_KEYS = Set.of("page", "size", "sort", "startDate", "endDate");

    private static final Set<String> VALID_URL_KEYS = Arrays.stream(values())
            .filter(term -> !INTERNAL_KEYS.contains(term))
            .map(FilterTerms::getFilterKey)
            .filter(key -> !key.isEmpty())
            .collect(Collectors.toSet());

    public static void ensureAllTermsAreValid(MultiValueMap<String, String> filters) {
        if (filters == null || filters.isEmpty()) {
            return;
        }

        List<String> invalidKeys = filters.keySet().stream()
                // Se NÃO é uma chave de paginação...
                .filter(key -> !PAGINATION_KEYS.contains(key))
                // E também NÃO é uma chave de filtro válida...
                .filter(key -> !VALID_URL_KEYS.contains(key))
                .toList(); // ...Então é inválida.

        if (!invalidKeys.isEmpty()) {
            throw new IllegalArgumentException("Invalid or unknown filter terms: " + invalidKeys);
        }
    }

    public static FilterTerms getByFilterKey(String key) {
        return Arrays.stream(values())
                .filter(term -> term.getFilterKey().equals(key))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown filter key: " + key));
    }
}