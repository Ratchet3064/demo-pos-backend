package me.asell.demo_pos.dto.request;

import java.time.LocalDate;

import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;

/**
 * Order list filters (spec FR-ORD-1). Dates are shop-local days, both ends included.
 * Every field is optional.
 */
public record OrderFilter(
		LocalDate from,
		LocalDate to,
		String orderNumber,
		Long customerId,
		Long cashierId,
		PaymentMethod paymentMethod,
		OrderStatus status) {
}
