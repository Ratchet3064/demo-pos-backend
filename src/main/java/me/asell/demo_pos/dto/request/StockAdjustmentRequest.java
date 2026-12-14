package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import me.asell.demo_pos.entity.enums.StockMovementType;

/**
 * Manual stock change (spec FR-ITEM-4). RESTOCK must add stock, DAMAGE must remove it,
 * CORRECTION may do either. Checked in StockService.
 */
public record StockAdjustmentRequest(
		@NotNull @Min(-1_000_000) @Max(1_000_000) Integer changeQty,
		@NotNull StockMovementType type,
		@Size(max = 255) String note) {
}
