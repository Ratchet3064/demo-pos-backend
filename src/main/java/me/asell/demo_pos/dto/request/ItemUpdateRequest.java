package me.asell.demo_pos.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Edit an item's details and prices. Stock is not editable here: use a stock adjustment, so
 * every change is logged.
 */
public record ItemUpdateRequest(
		@NotBlank @Size(max = 50) String sku,
		@NotBlank @Size(max = 150) String name,
		@Size(max = 60) String category,
		@Size(max = 20) String unit,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal costPrice,
		@NotNull @DecimalMin(value = "0.01", message = "must be greater than 0") @Digits(integer = 10, fraction = 2)
		BigDecimal sellingPrice,
		@NotNull @PositiveOrZero @Max(1_000_000) Integer reorderLevel) {
}
