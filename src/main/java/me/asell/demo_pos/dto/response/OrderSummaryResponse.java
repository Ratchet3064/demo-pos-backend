package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;

/**
 * One row of an order list. {@code profit} is null for cashiers and then left out of the JSON;
 * {@code customerId}/{@code customerName} are left out for walk-in sales.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderSummaryResponse(
		Long id,
		String orderNumber,
		LocalDateTime orderDate,
		OrderStatus status,
		Long customerId,
		String customerName,
		String cashierName,
		PaymentMethod paymentMethod,
		BigDecimal discountAmount,
		BigDecimal total,
		BigDecimal profit) {

	public OrderSummaryResponse withoutCostData() {
		return new OrderSummaryResponse(id, orderNumber, orderDate, status, customerId, customerName, cashierName,
				paymentMethod, discountAmount, total, null);
	}
}
