package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class DateRangeUtilsTest {

	@Test
	void weekStartsOnMonday() {
		// Sunday 13 Dec 2026 belongs to the week 07-13 Dec (spec §11 scenario 8)
		assertThat(DateRangeUtils.startOfWeek(LocalDate.of(2026, 12, 13))).isEqualTo(LocalDate.of(2026, 12, 7));
		// Monday 14 Dec 2026 starts a new week
		assertThat(DateRangeUtils.startOfWeek(LocalDate.of(2026, 12, 14))).isEqualTo(LocalDate.of(2026, 12, 14));
	}

	@Test
	void monthStartsOnFirstDay() {
		assertThat(DateRangeUtils.startOfMonth(LocalDate.of(2026, 12, 14))).isEqualTo(LocalDate.of(2026, 12, 1));
	}

	@Test
	void rangeIsHalfOpenAndCoversWholeLastDay() {
		LocalDate day = LocalDate.of(2026, 12, 13);
		assertThat(DateRangeUtils.rangeStart(day)).isEqualTo(LocalDateTime.of(2026, 12, 13, 0, 0));
		assertThat(DateRangeUtils.rangeEndExclusive(day)).isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
	}
}
