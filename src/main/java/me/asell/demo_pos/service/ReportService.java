package me.asell.demo_pos.service;

import java.time.LocalDate;
import java.util.List;

import me.asell.demo_pos.dto.request.ReportPeriod;
import me.asell.demo_pos.dto.response.CsvExport;
import me.asell.demo_pos.dto.response.DashboardResponse;
import me.asell.demo_pos.dto.response.LowStockItemResponse;
import me.asell.demo_pos.dto.response.RevenueReportResponse;

/** Dashboard and reports (spec §4.8, §4.9). Voided orders never count. */
public interface ReportService {

	/** Today's figures. A CASHIER gets revenue, order count and low-stock count only. */
	DashboardResponse dashboard();

	/**
	 * Revenue & profit per bucket. {@code from}/{@code to} are optional and default to the
	 * period's usual range ending today.
	 */
	RevenueReportResponse revenue(ReportPeriod period, LocalDate from, LocalDate to);

	CsvExport revenueCsv(ReportPeriod period, LocalDate from, LocalDate to);

	/** Active items at or below their reorder level, lowest stock first. */
	List<LowStockItemResponse> lowStock(String category);

	CsvExport lowStockCsv(String category);
}
