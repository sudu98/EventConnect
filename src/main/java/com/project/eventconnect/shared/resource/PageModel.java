package com.project.eventconnect.shared.resource;


import org.springframework.data.domain.Page;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

public record PageModel<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static <T> PageModel<T> from(Page<T> page) {
        return new PageModel<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
