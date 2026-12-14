package me.asell.demo_pos.controller;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.ReportPeriod;
import me.asell.demo_pos.dto.response.CsvExport;
import me.asell.demo_pos.dto.response.DashboardResponse;
import me.asell.demo_pos.dto.response.LowStockItemResponse;
import me.asell.demo_pos.dto.response.RevenueReportResponse;
import me.asell.demo_pos.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard (any user; cost data only for ADMIN) and reports (ADMIN only), spec §6.6.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

	private static final MediaType TEXT_CSV = new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8);

	private final ReportService reportService;

	@GetMapping("/dashboard")
	public DashboardResponse dashboard() {
		return reportService.dashboard();
	}

	@GetMapping("/revenue")
	@PreAuthorize("hasRole('ADMIN')")
	public RevenueReportResponse revenue(
			@RequestParam(defaultValue = "DAILY") ReportPeriod period,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		return reportService.revenue(period, from, to);
	}

	@GetMapping("/revenue/export")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<byte[]> revenueExport(
			@RequestParam(defaultValue = "DAILY") ReportPeriod period,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		return csv(reportService.revenueCsv(period, from, to));
	}

	@GetMapping("/low-stock")
	@PreAuthorize("hasRole('ADMIN')")
	public List<LowStockItemResponse> lowStock(@RequestParam(required = false) String category) {
		return reportService.lowStock(category);
	}

	@GetMapping("/low-stock/export")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<byte[]> lowStockExport(@RequestParam(required = false) String category) {
		return csv(reportService.lowStockCsv(category));
	}

	private static ResponseEntity<byte[]> csv(CsvExport export) {
		return ResponseEntity.ok()
				.contentType(TEXT_CSV)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(export.filename()).build().toString())
				.body(export.content());
	}
}
