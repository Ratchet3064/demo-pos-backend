package me.asell.demo_pos.dto.request;

/** Bucket size of the revenue report (spec §4.9.2). */
public enum ReportPeriod {
	/** One calendar day; default range the last 30 days. */
	DAILY,
	/** One ISO week, Monday–Sunday; default range the last 12 weeks. */
	WEEKLY,
	/** One calendar month; default range the last 12 months. */
	MONTHLY
}
