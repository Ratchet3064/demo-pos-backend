package me.asell.demo_pos.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.ReportPeriod;
import me.asell.demo_pos.dto.response.CsvExport;
import me.asell.demo_pos.dto.response.DashboardResponse;
import me.asell.demo_pos.dto.response.LowStockItemResponse;
import me.asell.demo_pos.dto.response.RevenueReportResponse;
import me.asell.demo_pos.dto.response.RevenueRowResponse;
import me.asell.demo_pos.dto.response.TopItemResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.exception.BadRequestException;
import me.asell.demo_pos.mapper.LowStockMapper;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.ItemSpecifications;
import me.asell.demo_pos.repository.ReportRepository;
import me.asell.demo_pos.repository.projection.DailyItemsRow;
import me.asell.demo_pos.repository.projection.DailySalesRow;
import me.asell.demo_pos.repository.projection.DiscountedLineRow;
import me.asell.demo_pos.repository.projection.ItemSalesRow;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.ReportService;
import me.asell.demo_pos.util.CsvWriter;
import me.asell.demo_pos.util.DateRangeUtils;
import me.asell.demo_pos.util.DiscountAllocator;
import me.asell.demo_pos.util.MoneyUtils;
import me.asell.demo_pos.util.ReportBuckets;
import me.asell.demo_pos.util.ReportBuckets.Bucket;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Reports read the order snapshots (subtotal, discount, total, cost) only, never current item
 * prices, and count COMPLETED orders only. SQL sums per day; days are then rolled up into the
 * requested buckets here.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

	/** Longest report: about 13 months of days, or many years of weeks or months. */
	static final int MAX_BUCKETS = 400;
	private static final int TOP_ITEMS = 10;
	private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("EEE dd", Locale.ENGLISH);

	private final ReportRepository reportRepository;
	private final ItemRepository itemRepository;
	private final LowStockMapper lowStockMapper;
	private final Clock clock;

	// ---------- dashboard ----------

	@Override
	public DashboardResponse dashboard() {
		LocalDate today = LocalDate.now(clock);
		LocalDate weekStart = today.minusDays(6);
		Map<LocalDate, DailySalesRow> days = new HashMap<>();
		for (DailySalesRow row : dailySales(weekStart, today)) {
			days.put(row.getDay(), row);
		}

		List<DashboardResponse.DailyPoint> last7Days = new ArrayList<>();
		for (LocalDate day = weekStart; !day.isAfter(today); day = day.plusDays(1)) {
			Totals totals = new Totals().add(days.get(day));
			last7Days.add(new DashboardResponse.DailyPoint(day, SHORT_DAY.format(day), totals.net, totals.profit()));
		}
		Totals todayTotals = new Totals().add(days.get(today));
		DashboardResponse response = new DashboardResponse(today, todayTotals.net, todayTotals.orders,
				todayTotals.profit(), MoneyUtils.marginPercent(todayTotals.profit(), todayTotals.net),
				itemRepository.count(lowStockSpec(null)), last7Days);
		return SecurityUtils.isAdmin() ? response : response.withoutCostData();
	}

	// ---------- revenue & profit ----------

	@Override
	public RevenueReportResponse revenue(ReportPeriod period, LocalDate from, LocalDate to) {
		LocalDate end = to != null ? to : LocalDate.now(clock);
		LocalDate start = from != null ? from : ReportBuckets.defaultFrom(period, end);
		if (start.isAfter(end)) {
			throw new BadRequestException("The 'from' date must not be after the 'to' date.");
		}
		List<Bucket> plan = ReportBuckets.plan(period, start, end);
		if (plan.size() > MAX_BUCKETS) {
			throw new BadRequestException("The range is too long for a " + period.name().toLowerCase(Locale.ROOT)
					+ " report (at most " + MAX_BUCKETS + " rows). Choose a shorter range or a longer period.");
		}

		Map<LocalDate, Totals> buckets = new LinkedHashMap<>();
		plan.forEach(bucket -> buckets.put(bucket.start(), new Totals()));
		Totals summary = new Totals();
		for (DailySalesRow row : dailySales(start, end)) {
			buckets.get(ReportBuckets.bucketKey(period, row.getDay(), start)).add(row);
			summary.add(row);
		}
		for (DailyItemsRow row : reportRepository.dailyItemsSold(OrderStatus.COMPLETED,
				DateRangeUtils.rangeStart(start), DateRangeUtils.rangeEndExclusive(end))) {
			long sold = row.getItemsSold() == null ? 0 : row.getItemsSold();
			buckets.get(ReportBuckets.bucketKey(period, row.getDay(), start)).itemsSold += sold;
			summary.itemsSold += sold;
		}

		List<RevenueRowResponse> rows = plan.stream()
				.map(bucket -> buckets.get(bucket.start()).toRow(bucket.label(), bucket.start(), bucket.end()))
				.toList();
		return new RevenueReportResponse(period, start, end, summary.toRow("Total", start, end), rows,
				topItems(start, end));
	}

	@Override
	public CsvExport revenueCsv(ReportPeriod period, LocalDate from, LocalDate to) {
		RevenueReportResponse report = revenue(period, from, to);
		CsvWriter csv = new CsvWriter().row("Period", "From", "To", "Orders", "Gross sales", "Discounts",
				"Net revenue", "COGS", "Profit", "Margin %", "Avg. order value", "Items sold");
		report.buckets().forEach(row -> csvRow(csv, row));
		csvRow(csv, report.summary());
		String filename = "revenue-" + period.name().toLowerCase(Locale.ROOT) + "-" + report.from() + "-to-"
				+ report.to() + ".csv";
		return new CsvExport(filename, csv.toBytes());
	}

	private static void csvRow(CsvWriter csv, RevenueRowResponse row) {
		csv.row(row.label(), row.start(), row.end(), row.orders(), row.grossSales(), row.discounts(),
				row.netRevenue(), row.cogs(), row.profit(), row.marginPercent(), row.avgOrderValue(), row.itemsSold());
	}

	/** Top items by revenue after each order's discount is shared across its lines. */
	private List<TopItemResponse> topItems(LocalDate from, LocalDate to) {
		var start = DateRangeUtils.rangeStart(from);
		var end = DateRangeUtils.rangeEndExclusive(to);
		Map<Long, ItemTotals> items = new HashMap<>();

		for (ItemSalesRow row : reportRepository.itemSalesWithoutDiscount(OrderStatus.COMPLETED, start, end)) {
			items.computeIfAbsent(row.getItemId(), id -> new ItemTotals(id, row.getSku(), row.getName()))
					.add(row.getQuantity(), row.getRevenue(), row.getCost());
		}

		List<DiscountedLineRow> lines = reportRepository.discountedLines(OrderStatus.COMPLETED, start, end);
		int i = 0;
		while (i < lines.size()) {
			// The lines of one order are next to each other (sorted by order id).
			int j = i;
			while (j < lines.size() && lines.get(j).getOrderId().equals(lines.get(i).getOrderId())) {
				j++;
			}
			List<DiscountedLineRow> order = lines.subList(i, j);
			List<BigDecimal> shares = DiscountAllocator.shares(order.get(0).getDiscountAmount(),
					order.get(0).getSubtotal(), order.stream().map(DiscountedLineRow::getLineTotal).toList());
			for (int k = 0; k < order.size(); k++) {
				DiscountedLineRow line = order.get(k);
				items.computeIfAbsent(line.getItemId(), id -> new ItemTotals(id, line.getSku(), line.getName()))
						.add(line.getQuantity().longValue(), line.getLineTotal().subtract(shares.get(k)),
								line.getLineCost());
			}
			i = j;
		}

		return items.values().stream()
				.sorted(Comparator.comparing((ItemTotals t) -> t.revenue).reversed()
						.thenComparing(t -> t.name, String.CASE_INSENSITIVE_ORDER))
				.limit(TOP_ITEMS)
				.map(ItemTotals::toResponse)
				.toList();
	}

	private List<DailySalesRow> dailySales(LocalDate from, LocalDate to) {
		return reportRepository.dailySales(OrderStatus.COMPLETED, DateRangeUtils.rangeStart(from),
				DateRangeUtils.rangeEndExclusive(to));
	}

	// ---------- low stock ----------

	@Override
	public List<LowStockItemResponse> lowStock(String category) {
		return itemRepository
				.findAll(lowStockSpec(category), Sort.by("stockQuantity").ascending().and(Sort.by("name")))
				.stream()
				.map(lowStockMapper::toLowStock)
				.toList();
	}

	@Override
	public CsvExport lowStockCsv(String category) {
		CsvWriter csv = new CsvWriter().row("SKU", "Name", "Category", "Unit", "Stock", "Reorder level",
				"Shortfall", "Cost price", "Status");
		for (LowStockItemResponse item : lowStock(category)) {
			csv.row(item.sku(), item.name(), item.category(), item.unit(), item.stockQuantity(), item.reorderLevel(),
					item.shortfall(), item.costPrice(),
					item.status() == LowStockItemResponse.Status.OUT_OF_STOCK ? "Out of stock" : "Low");
		}
		return new CsvExport("low-stock-" + LocalDate.now(clock) + ".csv", csv.toBytes());
	}

	private static Specification<Item> lowStockSpec(String category) {
		Specification<Item> spec = ItemSpecifications.isActive(true).and(ItemSpecifications.isLowStock());
		return StringUtils.hasText(category) ? spec.and(ItemSpecifications.hasCategory(category)) : spec;
	}

	// ---------- accumulators ----------

	/** Running totals of the metrics in spec §4.9.1. */
	private static final class Totals {
		long orders;
		long itemsSold;
		BigDecimal gross = MoneyUtils.ZERO;
		BigDecimal discounts = MoneyUtils.ZERO;
		BigDecimal net = MoneyUtils.ZERO;
		BigDecimal cogs = MoneyUtils.ZERO;

		Totals add(DailySalesRow row) {
			if (row != null) {
				orders += row.getOrders();
				gross = gross.add(MoneyUtils.round(row.getGrossSales()));
				discounts = discounts.add(MoneyUtils.round(row.getDiscounts()));
				net = net.add(MoneyUtils.round(row.getNetRevenue()));
				cogs = cogs.add(MoneyUtils.round(row.getCogs()));
			}
			return this;
		}

		BigDecimal profit() {
			return net.subtract(cogs);
		}

		RevenueRowResponse toRow(String label, LocalDate start, LocalDate end) {
			BigDecimal avg = orders == 0 ? MoneyUtils.ZERO
					: net.divide(BigDecimal.valueOf(orders), MoneyUtils.SCALE, MoneyUtils.ROUNDING);
			return new RevenueRowResponse(label, start, end, orders, gross, discounts, net, cogs, profit(),
					MoneyUtils.marginPercent(profit(), net), avg, itemsSold);
		}
	}

	private static final class ItemTotals {
		final Long itemId;
		final String sku;
		final String name;
		long quantity;
		BigDecimal revenue = MoneyUtils.ZERO;
		BigDecimal cost = MoneyUtils.ZERO;

		ItemTotals(Long itemId, String sku, String name) {
			this.itemId = itemId;
			this.sku = sku;
			this.name = name;
		}

		void add(Long qty, BigDecimal lineRevenue, BigDecimal lineCost) {
			quantity += qty == null ? 0 : qty;
			revenue = revenue.add(MoneyUtils.round(lineRevenue));
			cost = cost.add(MoneyUtils.round(lineCost));
		}

		TopItemResponse toResponse() {
			BigDecimal profit = revenue.subtract(cost);
			return new TopItemResponse(itemId, sku, name, quantity, revenue, cost, profit,
					MoneyUtils.marginPercent(profit, revenue));
		}
	}
}
