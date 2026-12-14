package me.asell.demo_pos.util;

import java.math.BigDecimal;

import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.exception.InsufficientPaymentException;
import me.asell.demo_pos.exception.InvalidDiscountException;

/**
 * Discount and change rules of the checkout (spec §4.5.2 – §4.5.4). Pure functions, so every
 * rule is unit-tested without a database.
 */
public final class CheckoutCalculator {

	private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

	private CheckoutCalculator() {
	}

	/**
	 * The discount amount for an order subtotal.
	 * <ul>
	 * <li>NONE: 0.00 (any value is ignored)</li>
	 * <li>PERCENTAGE: value 0–100, amount = round(subtotal × value ÷ 100, 2)</li>
	 * <li>FIXED: value 0–subtotal, amount = value</li>
	 * </ul>
	 *
	 * @throws InvalidDiscountException when the value is missing or out of range
	 */
	public static BigDecimal discountAmount(BigDecimal subtotal, DiscountType type, BigDecimal value) {
		if (type == null || type == DiscountType.NONE) {
			return MoneyUtils.ZERO;
		}
		if (value == null) {
			throw new InvalidDiscountException("Enter a discount value.");
		}
		if (value.signum() < 0) {
			throw new InvalidDiscountException("The discount cannot be negative.");
		}
		return switch (type) {
			case PERCENTAGE -> {
				if (value.compareTo(ONE_HUNDRED) > 0) {
					throw new InvalidDiscountException("A percentage discount must be between 0 and 100.");
				}
				yield MoneyUtils.percentOf(subtotal, value);
			}
			case FIXED -> {
				BigDecimal amount = MoneyUtils.round(value);
				if (amount.compareTo(subtotal) > 0) {
					throw new InvalidDiscountException("The discount (Rs. " + amount.toPlainString()
							+ ") cannot be more than the subtotal (Rs. " + subtotal.toPlainString() + ").");
				}
				yield amount;
			}
			case NONE -> MoneyUtils.ZERO;
		};
	}

	/**
	 * Change for a cash payment: tendered − total.
	 *
	 * @throws InsufficientPaymentException when nothing or too little was tendered
	 */
	public static BigDecimal change(BigDecimal total, BigDecimal tendered) {
		if (tendered == null) {
			throw new InsufficientPaymentException("Enter the amount tendered for a cash payment.");
		}
		BigDecimal paid = MoneyUtils.round(tendered);
		if (paid.compareTo(total) < 0) {
			throw new InsufficientPaymentException("Amount tendered (Rs. " + paid.toPlainString()
					+ ") is less than the total (Rs. " + total.toPlainString() + ").");
		}
		return paid.subtract(total);
	}
}
