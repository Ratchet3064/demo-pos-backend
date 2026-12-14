package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Full item for ADMIN. {@code marginPercent} = (selling − cost) ÷ selling × 100.
 */
public record ItemResponse(
		Long id,
		String sku,
		String name,
		String category,
		String unit,
		BigDecimal costPrice,
		BigDecimal sellingPrice,
		BigDecimal unitProfit,
		BigDecimal marginPercent,
		int stockQuantity,
		int reorderLevel,
		boolean lowStock,
		boolean active,
		LocalDateTime createdAt,
		LocalDateTime updatedAt) implements ItemView {
}
