package me.asell.demo_pos.dto.request;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.PaymentMethod;

/**
 * Checkout (spec §6.5). The client sends no prices or totals: the backend calculates them.
 * {@code customerId} null means a walk-in customer. {@code discountType} null means NONE.
 */
public record CheckoutRequest(
		Long customerId,
		@NotEmpty(message = "add at least one item") @Size(max = 200) List<@Valid @NotNull CheckoutLineRequest> items,
		DiscountType discountType,
		@DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal discountValue,
		@Size(max = 255) String discountNote,
		@NotNull PaymentMethod paymentMethod,
		@DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal amountTendered,
		@Size(max = 50) String cardReference) {

	public CheckoutRequest {
		discountType = discountType == null ? DiscountType.NONE : discountType;
		discountNote = blankToNull(discountNote);
		cardReference = blankToNull(cardReference);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
