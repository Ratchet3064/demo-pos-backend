package me.asell.demo_pos.dto.response;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Stable page shape for the frontend (architecture §5), instead of Spring's internal Page JSON.
 * {@code page} is zero-based.
 */
public record PageResponse<T>(
		List<T> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public static <T> PageResponse<T> from(Page<T> page) {
		return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages());
	}
}
