package mx.udg.cucei.proyectosmodulares.dto;

import org.springframework.data.domain.Page;

import java.util.List;

// Our own shape for paged responses, so the JSON doesn't depend on how Spring serializes PageImpl
public record PageDto<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    public static <T> PageDto<T> of(Page<T> page) {
        return new PageDto<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
