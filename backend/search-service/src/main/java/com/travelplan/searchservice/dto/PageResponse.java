package com.travelplan.searchservice.dto;

import java.util.List;

// same JSON fields as Spring Data Page, so the frontend Pagination<T> works as is
public record PageResponse<T>(
        List<T> content,
        boolean empty,
        boolean first,
        boolean last,
        int number,
        int numberOfElements,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        boolean last = totalPages == 0 || page >= totalPages - 1;

        return new PageResponse<>(
                content,
                content.isEmpty(),
                page == 0,
                last,
                page,
                content.size(),
                size,
                totalElements,
                totalPages);
    }

}
