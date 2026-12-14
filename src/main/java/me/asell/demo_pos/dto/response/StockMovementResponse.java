package me.asell.demo_pos.dto.response;

import java.time.LocalDateTime;

import me.asell.demo_pos.entity.enums.StockMovementType;

public record StockMovementResponse(
		Long id,
		int changeQty,
		int balanceAfter,
		StockMovementType type,
		String reference,
		String performedBy,
		LocalDateTime createdAt) {
}
