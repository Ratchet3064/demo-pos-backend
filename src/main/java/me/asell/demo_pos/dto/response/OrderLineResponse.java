package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;

/** A bill line from the order's snapshot. Cost is never included. */
public record OrderLineResponse(
		Long id,
		Long itemId,
		String itemName,
		String sku,
		BigDecimal unitPrice,
		int quantity,
		BigDecimal lineTotal) {
}
