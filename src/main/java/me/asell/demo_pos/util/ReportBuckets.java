package me.asell.demo_pos.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import me.asell.demo_pos.dto.request.ReportPeriod;

/**
 * Splits a report range into day, week (Monday–Sunday) or month buckets (spec §4.9.2). Buckets
 * that fall partly outside the range are cut to it, and every bucket is listed, sales or not.
 */
public final class ReportBuckets {

	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
	private static final DateTimeFormatter DAY_NO_YEAR = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
	private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

	/** One bucket: {@code start} and {@code end} are inclusive dates. */
	public record Bucket(LocalDate start, LocalDate end, String label) {
	}

	private ReportBuckets() {
	}

	/** The default start of the range ending {@code today}: 30 days, 12 weeks or 12 months. */
	public static LocalDate defaultFrom(ReportPeriod period, LocalDate today) {
		return switch (period) {
			case DAILY -> today.minusDays(29);
			case WEEKLY -> DateRangeUtils.startOfWeek(today).minusWeeks(11);
			case MONTHLY -> DateRangeUtils.startOfMonth(today).minusMonths(11);
		};
	}

	/** Start of the (uncut) bucket that contains {@code day}. */
	public static LocalDate periodStart(ReportPeriod period, LocalDate day) {
		return switch (period) {
			case DAILY -> day;
			case WEEKLY -> DateRangeUtils.startOfWeek(day);
			case MONTHLY -> DateRangeUtils.startOfMonth(day);
		};
	}

	/** Start of the bucket, cut to the range, that {@code day} is counted in. */
	public static LocalDate bucketKey(ReportPeriod period, LocalDate day, LocalDate from) {
		LocalDate start = periodStart(period, day);
		return start.isBefore(from) ? from : start;
	}

	/** Every bucket from {@code from} to {@code to} (both inclusive), oldest first. */
	public static List<Bucket> plan(ReportPeriod period, LocalDate from, LocalDate to) {
		List<Bucket> buckets = new ArrayList<>();
		LocalDate start = from;
		while (!start.isAfter(to)) {
			LocalDate nextPeriod = switch (period) {
				case DAILY -> start.plusDays(1);
				case WEEKLY -> DateRangeUtils.startOfWeek(start).plusWeeks(1);
				case MONTHLY -> DateRangeUtils.startOfMonth(start).plusMonths(1);
			};
			LocalDate end = nextPeriod.minusDays(1);
			if (end.isAfter(to)) {
				end = to;
			}
			buckets.add(new Bucket(start, end, label(period, start, end)));
			start = nextPeriod;
		}
		return buckets;
	}

	/** "14 Dec 2026", "07 Dec – 13 Dec 2026" (years shown on both sides when they differ), "Dec 2026". */
	static String label(ReportPeriod period, LocalDate start, LocalDate end) {
		return switch (period) {
			case DAILY -> DAY.format(start);
			case WEEKLY -> (start.getYear() == end.getYear() ? DAY_NO_YEAR.format(start) : DAY.format(start))
					+ " – " + DAY.format(end);
			case MONTHLY -> MONTH.format(start);
		};
	}
}
