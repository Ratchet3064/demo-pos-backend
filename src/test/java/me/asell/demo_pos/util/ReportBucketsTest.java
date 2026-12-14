package me.asell.demo_pos.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import me.asell.demo_pos.dto.request.ReportPeriod;
import me.asell.demo_pos.util.ReportBuckets.Bucket;
import org.junit.jupiter.api.Test;

class ReportBucketsTest {

	@Test
	void sundayLateEveningBelongsToTheWeekThatEndsThatDayOfScenario8() {
		LocalDate sunday = LocalDate.of(2026, 12, 13);
		assertThat(ReportBuckets.bucketKey(ReportPeriod.WEEKLY, sunday, LocalDate.of(2026, 11, 1)))
				.isEqualTo(LocalDate.of(2026, 12, 7));
		assertThat(ReportBuckets.bucketKey(ReportPeriod.WEEKLY, LocalDate.of(2026, 12, 14), LocalDate.of(2026, 11, 1)))
				.isEqualTo(LocalDate.of(2026, 12, 14));
	}

	@Test
	void weeklyBucketsRunMondayToSundayAndAreCutToTheRange() {
		List<Bucket> buckets = ReportBuckets.plan(ReportPeriod.WEEKLY, LocalDate.of(2026, 12, 2),
				LocalDate.of(2026, 12, 15));
		assertThat(buckets).containsExactly(
				new Bucket(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 6), "02 Dec – 06 Dec 2026"),
				new Bucket(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 13), "07 Dec – 13 Dec 2026"),
				new Bucket(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15), "14 Dec – 15 Dec 2026"));
		// a day in a cut first bucket is counted under the range start
		assertThat(ReportBuckets.bucketKey(ReportPeriod.WEEKLY, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 2)))
				.isEqualTo(LocalDate.of(2026, 12, 2));
	}

	@Test
	void weekAcrossNewYearShowsBothYears() {
		List<Bucket> buckets = ReportBuckets.plan(ReportPeriod.WEEKLY, LocalDate.of(2025, 12, 29),
				LocalDate.of(2026, 1, 4));
		assertThat(buckets).extracting(Bucket::label).containsExactly("29 Dec 2025 – 04 Jan 2026");
	}

	@Test
	void dailyAndMonthlyBucketsAndLabels() {
		assertThat(ReportBuckets.plan(ReportPeriod.DAILY, LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 14)))
				.extracting(Bucket::label).containsExactly("13 Dec 2026", "14 Dec 2026");
		assertThat(ReportBuckets.plan(ReportPeriod.MONTHLY, LocalDate.of(2026, 10, 15), LocalDate.of(2026, 12, 14)))
				.containsExactly(
						new Bucket(LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31), "Oct 2026"),
						new Bucket(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "Nov 2026"),
						new Bucket(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 14), "Dec 2026"));
	}

	@Test
	void defaultRanges() {
		LocalDate today = LocalDate.of(2026, 12, 15); // a Tuesday
		assertThat(ReportBuckets.defaultFrom(ReportPeriod.DAILY, today)).isEqualTo(LocalDate.of(2026, 11, 16));
		assertThat(ReportBuckets.defaultFrom(ReportPeriod.WEEKLY, today)).isEqualTo(LocalDate.of(2026, 9, 28));
		assertThat(ReportBuckets.defaultFrom(ReportPeriod.MONTHLY, today)).isEqualTo(LocalDate.of(2026, 1, 1));
		assertThat(ReportBuckets.plan(ReportPeriod.DAILY, LocalDate.of(2026, 11, 16), today)).hasSize(30);
		assertThat(ReportBuckets.plan(ReportPeriod.WEEKLY, LocalDate.of(2026, 9, 28), today)).hasSize(12);
		assertThat(ReportBuckets.plan(ReportPeriod.MONTHLY, LocalDate.of(2026, 1, 1), today)).hasSize(12);
	}
}
