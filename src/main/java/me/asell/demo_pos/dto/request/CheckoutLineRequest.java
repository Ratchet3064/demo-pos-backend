package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** One cart line: only the item and quantity. Prices are always loaded by the backend. */
public record CheckoutLineRequest(
		@NotNull Long itemId,
		@NotNull @Min(1) @Max(100_000) Integer quantity) {
}
