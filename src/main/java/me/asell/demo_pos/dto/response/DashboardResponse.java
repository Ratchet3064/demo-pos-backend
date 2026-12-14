package me.asell.demo_pos.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Dashboard figures for today (spec §4.8). Profit, margin and the 7-day chart are left out
 * (null, so not sent) for a CASHIER. {@code todayMarginPercent} is also absent when there is no
 * revenue yet.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardResponse(
		LocalDate date,
		BigDecimal todayRevenue,
		long todayOrders,
		BigDecimal todayProfit,
		BigDecimal todayMarginPercent,
		long lowStockCount,
		List<DailyPoint> last7Days) {

	/** Net revenue and profit of one day, oldest first; days without sales are zero. */
	public record DailyPoint(LocalDate date, String label, BigDecimal revenue, BigDecimal profit) {
	}

	public DashboardResponse withoutCostData() {
		return new DashboardResponse(date, todayRevenue, todayOrders, null, null, lowStockCount, null);
	}
}
