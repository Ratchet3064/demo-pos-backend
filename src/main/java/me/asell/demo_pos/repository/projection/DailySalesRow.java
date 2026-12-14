package me.asell.demo_pos.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Completed-order totals of one day (shop time). */
public interface DailySalesRow {

	LocalDate getDay();

	Long getOrders();

	BigDecimal getGrossSales();

	BigDecimal getDiscounts();

	BigDecimal getNetRevenue();

	BigDecimal getCogs();
}
