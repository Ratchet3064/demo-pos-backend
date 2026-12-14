package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The metrics of spec §4.9.1 for one bucket, or for the whole range (the summary and totals
 * row). {@code start} and {@code end} are inclusive. {@code marginPercent} is null when net
 * revenue is zero (shown as "—").
 */
public record RevenueRowResponse(
		String label,
		LocalDate start,
		LocalDate end,
		long orders,
		BigDecimal grossSales,
		BigDecimal discounts,
		BigDecimal netRevenue,
		BigDecimal cogs,
		BigDecimal profit,
		BigDecimal marginPercent,
		BigDecimal avgOrderValue,
		long itemsSold) {
}
