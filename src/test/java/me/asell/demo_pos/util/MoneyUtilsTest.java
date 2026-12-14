package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class MoneyUtilsTest {

	@Test
	void roundUsesHalfUpToTwoDecimals() {
		assertThat(MoneyUtils.round(new BigDecimal("10.005"))).isEqualByComparingTo("10.01");
		assertThat(MoneyUtils.round(new BigDecimal("10.004"))).isEqualByComparingTo("10.00");
		assertThat(MoneyUtils.round(null)).isEqualTo(new BigDecimal("0.00"));
	}

	@Test
	void multiplyGivesLineTotal() {
		assertThat(MoneyUtils.multiply(new BigDecimal("1150.00"), 2)).isEqualTo(new BigDecimal("2300.00"));
	}

	@Test
	void percentOfMatchesSpecExample() {
		// spec §11 scenario 1: 10% of Rs. 2,660.00 = Rs. 266.00
		assertThat(MoneyUtils.percentOf(new BigDecimal("2660.00"), new BigDecimal("10")))
				.isEqualTo(new BigDecimal("266.00"));
		assertThat(MoneyUtils.percentOf(new BigDecimal("99.99"), new BigDecimal("12.5")))
				.isEqualTo(new BigDecimal("12.50"));
	}

	@Test
	void marginPercentMatchesSpecExample() {
		// spec §11 scenario 3: profit 280.00 on net revenue 1,080.00 = 25.93%
		assertThat(MoneyUtils.marginPercent(new BigDecimal("280.00"), new BigDecimal("1080.00")))
				.isEqualTo(new BigDecimal("25.93"));
	}

	@Test
	void marginPercentIsNullWhenNoRevenue() {
		assertThat(MoneyUtils.marginPercent(BigDecimal.ZERO, BigDecimal.ZERO)).isNull();
	}
}
