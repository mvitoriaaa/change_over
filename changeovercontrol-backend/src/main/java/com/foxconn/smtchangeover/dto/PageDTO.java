package com.foxconn.smtchangeover.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Wrapper enxuto de paginação para respostas REST — evita a serialização
 * redundante do {@link Page} do Spring (pageable/sort repetidos).
 */
public record PageDTO<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageDTO<T> from(Page<T> page) {
        return new PageDTO<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
