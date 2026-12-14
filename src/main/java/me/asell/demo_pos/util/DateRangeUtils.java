package me.asell.demo_pos.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Calendar boundaries for "today" and for report buckets. Dates are local to the shop's time zone
 * (Asia/Colombo); weeks run Monday–Sunday (ISO). Ranges are half-open: {@code [start, end)}.
 */
public final class DateRangeUtils {

	private DateRangeUtils() {
	}

	/** Monday of the week containing {@code date}. */
	public static LocalDate startOfWeek(LocalDate date) {
		return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}

	/** First day of the month containing {@code date}. */
	public static LocalDate startOfMonth(LocalDate date) {
		return date.withDayOfMonth(1);
	}

	/** Inclusive start of the range: {@code from} at 00:00. */
	public static LocalDateTime rangeStart(LocalDate from) {
		return from.atStartOfDay();
	}

	/** Exclusive end of the range: the day after {@code toInclusive} at 00:00. */
	public static LocalDateTime rangeEndExclusive(LocalDate toInclusive) {
		return toInclusive.plusDays(1).atStartOfDay();
	}
}
