package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;

/**
 * Item for CASHIER: no cost price, profit or margin.
 */
public record ItemCashierResponse(
		Long id,
		String sku,
		String name,
		String category,
		String unit,
		BigDecimal sellingPrice,
		int stockQuantity,
		int reorderLevel,
		boolean lowStock,
		boolean active) implements ItemView {
}
