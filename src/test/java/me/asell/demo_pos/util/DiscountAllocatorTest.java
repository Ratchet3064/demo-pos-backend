package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

class DiscountAllocatorTest {

	private static BigDecimal m(String value) {
		return new BigDecimal(value);
	}

	@Test
	void sharesFollowLineTotalsAndTheLastLineTakesTheRemainder() {
		// 100 / 3 lines of 100.00: 33.33 + 33.33 + 33.34
		assertThat(DiscountAllocator.shares(m("100.00"), m("300.00"), List.of(m("100.00"), m("100.00"), m("100.00"))))
				.containsExactly(m("33.33"), m("33.33"), m("33.34"));
		assertThat(DiscountAllocator.shares(m("100.00"), m("300.00"), List.of(m("100.00"), m("200.00"))))
				.containsExactly(m("33.33"), m("66.67"));
	}

	@Test
	void sharesAlwaysAddUpToTheDiscount() {
		List<BigDecimal> lines = List.of(m("2300.00"), m("360.00"), m("0.99"));
		BigDecimal subtotal = m("2660.99");
		List<BigDecimal> shares = DiscountAllocator.shares(m("266.10"), subtotal, lines);
		assertThat(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("266.10");
	}

	@Test
	void noDiscountGivesZeroShares() {
		assertThat(DiscountAllocator.shares(m("0.00"), m("50.00"), List.of(m("20.00"), m("30.00"))))
				.containsExactly(m("0.00"), m("0.00"));
		assertThat(DiscountAllocator.shares(m("5.00"), m("5.00"), List.of())).isEmpty();
	}
}
