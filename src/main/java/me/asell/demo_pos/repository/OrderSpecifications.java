package me.asell.demo_pos.repository;

import java.time.LocalDateTime;
import java.util.Locale;

import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filters for the order list (spec FR-ORD-1).
 */
public final class OrderSpecifications {

	private static final char ESCAPE = '\\';

	private OrderSpecifications() {
	}

	public static Specification<Order> orderedFrom(LocalDateTime start) {
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("orderDate"), start);
	}

	public static Specification<Order> orderedBefore(LocalDateTime endExclusive) {
		return (root, query, cb) -> cb.lessThan(root.get("orderDate"), endExclusive);
	}

	/** Order number contains the text, case-insensitive (e.g. "0012" or "20261214"). */
	public static Specification<Order> orderNumberContains(String text) {
		String pattern = "%" + text.trim().toUpperCase(Locale.ROOT)
				.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
		return (root, query, cb) -> cb.like(cb.upper(root.get("orderNumber")), pattern, ESCAPE);
	}

	public static Specification<Order> hasCustomer(Long customerId) {
		return (root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId);
	}

	public static Specification<Order> hasCashier(Long cashierId) {
		return (root, query, cb) -> cb.equal(root.get("cashier").get("id"), cashierId);
	}

	public static Specification<Order> hasPaymentMethod(PaymentMethod method) {
		return (root, query, cb) -> cb.equal(root.get("paymentMethod"), method);
	}

	public static Specification<Order> hasStatus(OrderStatus status) {
		return (root, query, cb) -> cb.equal(root.get("status"), status);
	}
}
