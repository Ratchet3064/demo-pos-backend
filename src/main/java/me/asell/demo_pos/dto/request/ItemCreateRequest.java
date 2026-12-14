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
 * New item. {@code stockQuantity} is the opening stock, logged as a RESTOCK movement.
 * After creation, stock changes only through stock adjustments.
 */
public record ItemCreateRequest(
		@NotBlank @Size(max = 50) String sku,
		@NotBlank @Size(max = 150) String name,
		@Size(max = 60) String category,
		@Size(max = 20) String unit,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal costPrice,
		@NotNull @DecimalMin(value = "0.01", message = "must be greater than 0") @Digits(integer = 10, fraction = 2)
		BigDecimal sellingPrice,
		@NotNull @PositiveOrZero @Max(1_000_000) Integer stockQuantity,
		@NotNull @PositiveOrZero @Max(1_000_000) Integer reorderLevel) {
}
