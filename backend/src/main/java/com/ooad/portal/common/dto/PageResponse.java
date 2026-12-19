package com.ooad.portal.common.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Unified immutable pagination payload embedded inside {@link ApiResponse}.
 *
 * @param <T>
 *            item type
 * @author @Sonsiunhan
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages, boolean hasNext) {

	public PageResponse {
		items = items == null ? List.of() : List.copyOf(items);
	}

	/**
	 * Converts a Spring Data {@link Page} into an immutable {@link PageResponse}.
	 *
	 * @author @Sonsiunhan
	 */
	public static <T> PageResponse<T> from(Page<T> springPage) {
		return new PageResponse<>(List.copyOf(springPage.getContent()), springPage.getNumber(), springPage.getSize(),
				springPage.getTotalElements(), springPage.getTotalPages(), springPage.hasNext());
	}
}
