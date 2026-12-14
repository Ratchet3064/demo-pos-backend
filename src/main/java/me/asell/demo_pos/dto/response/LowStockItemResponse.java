package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;

/**
 * An active item at or below its reorder level (spec §4.9.3). {@code shortfall} is
 * {@code reorderLevel − stock}; {@code status} is OUT_OF_STOCK (stock 0) or LOW.
 */
public record LowStockItemResponse(
		Long id,
		String sku,
		String name,
		String category,
		String unit,
		int stockQuantity,
		int reorderLevel,
		int shortfall,
		BigDecimal costPrice,
		Status status) {

	public enum Status {
		OUT_OF_STOCK, LOW
	}
}
