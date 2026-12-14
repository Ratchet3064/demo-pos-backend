package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.exception.InsufficientPaymentException;
import me.asell.demo_pos.exception.InvalidDiscountException;
import org.junit.jupiter.api.Test;

/** Discount and change rules (spec §4.5.2 – §4.5.4, acceptance scenarios 1–3). */
class CheckoutCalculatorTest {

	private static BigDecimal rs(String value) {
		return new BigDecimal(value);
	}

	@Test
	void percentageDiscountOfSpecScenario1() {
		BigDecimal discount = CheckoutCalculator.discountAmount(rs("2660.00"), DiscountType.PERCENTAGE, rs("10"));
		assertThat(discount).isEqualByComparingTo("266.00");
		assertThat(CheckoutCalculator.change(rs("2394.00"), rs("2500.00"))).isEqualByComparingTo("106.00");
	}

	@Test
	void percentageDiscountIsRoundedHalfUp() {
		// 12.5% of 99.99 = 12.49875 → 12.50
		assertThat(CheckoutCalculator.discountAmount(rs("99.99"), DiscountType.PERCENTAGE, rs("12.5")))
				.isEqualByComparingTo("12.50");
		// 33.33% of 10.00 = 3.333 → 3.33
		assertThat(CheckoutCalculator.discountAmount(rs("10.00"), DiscountType.PERCENTAGE, rs("33.33")))
				.isEqualByComparingTo("3.33");
	}

	@Test
	void percentageDiscountLimits() {
		assertThat(CheckoutCalculator.discountAmount(rs("500.00"), DiscountType.PERCENTAGE, rs("100")))
				.isEqualByComparingTo("500.00");
		assertThat(CheckoutCalculator.discountAmount(rs("500.00"), DiscountType.PERCENTAGE, rs("0")))
				.isEqualByComparingTo("0.00");
		assertThatThrownBy(() -> CheckoutCalculator.discountAmount(rs("500.00"), DiscountType.PERCENTAGE, rs("100.01")))
				.isInstanceOf(InvalidDiscountException.class);
		assertThatThrownBy(() -> CheckoutCalculator.discountAmount(rs("500.00"), DiscountType.PERCENTAGE, null))
				.isInstanceOf(InvalidDiscountException.class);
	}

	@Test
	void fixedDiscountOfSpecScenario2() {
		assertThat(CheckoutCalculator.discountAmount(rs("1000.00"), DiscountType.FIXED, rs("150.00")))
				.isEqualByComparingTo("150.00");
		assertThat(CheckoutCalculator.discountAmount(rs("1000.00"), DiscountType.FIXED, rs("1000.00")))
				.isEqualByComparingTo("1000.00");
		assertThatThrownBy(() -> CheckoutCalculator.discountAmount(rs("1000.00"), DiscountType.FIXED, rs("1200.00")))
				.isInstanceOf(InvalidDiscountException.class)
				.hasMessageContaining("cannot be more than the subtotal");
		assertThatThrownBy(() -> CheckoutCalculator.discountAmount(rs("1000.00"), DiscountType.FIXED, rs("-1.00")))
				.isInstanceOf(InvalidDiscountException.class);
	}

	@Test
	void noDiscountIgnoresTheValue() {
		assertThat(CheckoutCalculator.discountAmount(rs("1000.00"), DiscountType.NONE, rs("999")))
				.isEqualByComparingTo("0.00");
		assertThat(CheckoutCalculator.discountAmount(rs("1000.00"), null, null)).isEqualByComparingTo("0.00");
	}

	@Test
	void profitAndMarginOfSpecScenario3() {
		// cost 80, price 120, qty 10, 10% discount
		BigDecimal subtotal = MoneyUtils.multiply(rs("120.00"), 10);
		BigDecimal total = subtotal.subtract(CheckoutCalculator.discountAmount(subtotal, DiscountType.PERCENTAGE, rs("10")));
		BigDecimal profit = total.subtract(MoneyUtils.multiply(rs("80.00"), 10));
		assertThat(total).isEqualByComparingTo("1080.00");
		assertThat(profit).isEqualByComparingTo("280.00");
		assertThat(MoneyUtils.marginPercent(profit, total)).isEqualByComparingTo("25.93");
	}

	@Test
	void changeRequiresEnoughCash() {
		assertThat(CheckoutCalculator.change(rs("850.00"), rs("850.00"))).isEqualByComparingTo("0.00");
		assertThatThrownBy(() -> CheckoutCalculator.change(rs("850.00"), rs("849.99")))
				.isInstanceOf(InsufficientPaymentException.class);
		assertThatThrownBy(() -> CheckoutCalculator.change(rs("850.00"), null))
				.isInstanceOf(InsufficientPaymentException.class);
	}

	@Test
	void orderNumberFormat() {
		assertThat(OrderNumberGenerator.format(LocalDate.of(2026, 12, 14), 1)).isEqualTo("INV-20261214-0001");
		assertThat(OrderNumberGenerator.format(LocalDate.of(2026, 1, 5), 123)).isEqualTo("INV-20260105-0123");
	}
}
