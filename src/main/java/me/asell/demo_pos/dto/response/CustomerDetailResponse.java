package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Customer detail page (spec FR-CUST-2): contact details plus the number of completed orders
 * and the total spent. Voided orders are not counted.
 */
public record CustomerDetailResponse(
		Long id,
		String name,
		String phone,
		String email,
		String address,
		boolean active,
		long orderCount,
		BigDecimal totalSpent,
		LocalDateTime createdAt,
		LocalDateTime updatedAt) {
}
