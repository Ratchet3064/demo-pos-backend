package me.asell.demo_pos.dto.response;

import java.time.LocalDate;
import java.util.List;

import me.asell.demo_pos.dto.request.ReportPeriod;

/** Revenue & profit report (spec §4.9.2): summary, one row per bucket, top 10 items. */
public record RevenueReportResponse(
		ReportPeriod period,
		LocalDate from,
		LocalDate to,
		RevenueRowResponse summary,
		List<RevenueRowResponse> buckets,
		List<TopItemResponse> topItems) {
}
