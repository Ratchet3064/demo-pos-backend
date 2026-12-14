package me.asell.demo_pos.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Shares an order-level discount across its lines, for item-level profit only (spec §4.9.2):
 * each line gets {@code discount × lineTotal ÷ subtotal}, rounded to 2 decimals, and the last
 * line takes the rounding remainder so the shares add up to the discount exactly.
 */
public final class DiscountAllocator {

	private DiscountAllocator() {
	}

	/** One share per line total, in the same order. */
	public static List<BigDecimal> shares(BigDecimal discount, BigDecimal subtotal, List<BigDecimal> lineTotals) {
		List<BigDecimal> shares = new ArrayList<>(lineTotals.size());
		if (lineTotals.isEmpty()) {
			return shares;
		}
		if (discount == null || discount.signum() == 0 || subtotal == null || subtotal.signum() == 0) {
			lineTotals.forEach(line -> shares.add(MoneyUtils.ZERO));
			return shares;
		}
		BigDecimal allocated = MoneyUtils.ZERO;
		for (int i = 0; i < lineTotals.size() - 1; i++) {
			BigDecimal share = discount.multiply(lineTotals.get(i))
					.divide(subtotal, MoneyUtils.SCALE, MoneyUtils.ROUNDING);
			shares.add(share);
			allocated = allocated.add(share);
		}
		shares.add(MoneyUtils.round(discount.subtract(allocated)));
		return shares;
	}
}
