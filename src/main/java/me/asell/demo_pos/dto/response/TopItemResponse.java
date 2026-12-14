package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;

/**
 * An item's sales in the report range. {@code revenue} is after each order's discount is shared
 * out across its lines (spec §4.9.2).
 */
public record TopItemResponse(
		Long itemId,
		String sku,
		String name,
		long quantitySold,
		BigDecimal revenue,
		BigDecimal cost,
		BigDecimal profit,
		BigDecimal marginPercent) {
}
