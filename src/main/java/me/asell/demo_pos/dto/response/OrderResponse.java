package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;

/**
 * A full order: everything the bill needs. {@code totalCost}, {@code profit} and
 * {@code marginPercent} are null for cashiers and then left out of the JSON (spec §3).
 * Null fields that do not apply (customer for a walk-in, change for a card payment) are
 * left out too.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderResponse(
		Long id,
		String orderNumber,
		LocalDateTime orderDate,
		OrderStatus status,
		CustomerRef customer,
		String cashierName,
		List<OrderLineResponse> lines,
		int itemCount,
		BigDecimal subtotal,
		DiscountType discountType,
		BigDecimal discountValue,
		BigDecimal discountAmount,
		String discountNote,
		BigDecimal total,
		PaymentMethod paymentMethod,
		BigDecimal amountTendered,
		BigDecimal changeAmount,
		String cardReference,
		BigDecimal totalCost,
		BigDecimal profit,
		BigDecimal marginPercent,
		String voidedByName,
		LocalDateTime voidedAt,
		String voidReason) {

	public record CustomerRef(Long id, String name, String phone) {
	}

	/** The same order without cost and profit, for a cashier. */
	public OrderResponse withoutCostData() {
		return new OrderResponse(id, orderNumber, orderDate, status, customer, cashierName, lines, itemCount,
				subtotal, discountType, discountValue, discountAmount, discountNote, total, paymentMethod,
				amountTendered, changeAmount, cardReference, null, null, null, voidedByName, voidedAt, voidReason);
	}
}
