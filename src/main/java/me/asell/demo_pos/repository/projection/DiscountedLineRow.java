package me.asell.demo_pos.repository.projection;

import java.math.BigDecimal;

/** One line of a discounted order, with what is needed to share the discount across lines. */
public interface DiscountedLineRow {

	Long getOrderId();

	BigDecimal getSubtotal();

	BigDecimal getDiscountAmount();

	Long getItemId();

	String getSku();

	String getName();

	Integer getQuantity();

	BigDecimal getLineTotal();

	BigDecimal getLineCost();
}
