package me.asell.demo_pos.repository.projection;

import java.math.BigDecimal;

/** One item's sales from orders without a discount, summed per item. */
public interface ItemSalesRow {

	Long getItemId();

	String getSku();

	String getName();

	Long getQuantity();

	BigDecimal getRevenue();

	BigDecimal getCost();
}
