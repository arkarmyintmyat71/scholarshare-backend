package com.scholarshare.scholarshare_backend.dto.responses;

import org.springframework.data.domain.Page;

import java.util.List;

/** Our own page shape, so the JSON does not depend on Spring Data's internal Page format. */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return from(page, page.getContent());
    }

    /** Same page numbers, but with the items already turned into responses. */
    public static <T> PageResponse<T> from(Page<?> page, List<T> content) {
        return new PageResponse<>(content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
