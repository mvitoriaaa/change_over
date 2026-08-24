package com.foxconn.smtchangeover.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@Data
public class PageableUtils {
    public static Pageable pageableWithoutSort(Pageable pageable) {
        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );
    }

    public <T> Page<T> createPageFromListWithSorting(List<T> fullList, Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            Comparator<T> comparator = createComparatorFromSort(pageable.getSort());
            fullList.sort(comparator);
        }

        int totalElements = fullList.size();
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), totalElements);

        List<T> pageContent = (start >= totalElements)
                ? Collections.emptyList()
                : fullList.subList(start, end);

        return new PageImpl<>(pageContent, pageable, totalElements);
    }

    private <T> Comparator<T> createComparatorFromSort(Sort sort) {
        Comparator<T> comparator = null;

        for (Sort.Order order : sort) {
            Comparator<T> fieldComparator = createFieldComparator(order.getProperty());

            if (order.getDirection() == Sort.Direction.DESC) {
                fieldComparator = fieldComparator.reversed();
            }

            comparator = (comparator == null) ? fieldComparator : comparator.thenComparing(fieldComparator);
        }

        return comparator != null ? comparator : (o1, o2) -> 0;
    }

    private <T> Comparator<T> createFieldComparator(String property) {
        return (o1, o2) -> {
            try {
                // Usar reflection para acessar o campo dinamicamente
                Object value1 = getFieldValue(o1, property);
                Object value2 = getFieldValue(o2, property);

                if (value1 == null && value2 == null) return 0;
                if (value1 == null) return -1;
                if (value2 == null) return 1;

                if (value1 instanceof Comparable) {
                    return ((Comparable<Object>) value1).compareTo(value2);
                }

                return value1.toString().compareTo(value2.toString());
            } catch (Exception e) {
                log.warn("Erro ao comparar campo {}: {}", property, e.getMessage());
                return 0;
            }
        };
    }

    private <T> Object getFieldValue(T clazz, String property) throws Exception {
        String[] parts = property.split("\\.");
        Object current = clazz;

        for (String part : parts) {
            if (current == null) return null;

            String methodName = "get" + Character.toUpperCase(part.charAt(0)) + part.substring(1);
            Method method = current.getClass().getMethod(methodName);
            current = method.invoke(current);
        }

        return current;
    }

    public Pageable ensureDefaultSort(Pageable pageable, String sortField) {
        if (pageable.getSort().isSorted()) {
            return pageable;
        }

        Sort defaultSort = Sort.by(Sort.Direction.DESC, sortField);
        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                defaultSort
        );
    }
}
