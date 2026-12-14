package me.asell.demo_pos.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * All money arithmetic goes through here: scale 2, HALF_UP (spec §7). Never use double for money.
 */
public final class MoneyUtils {

	public static final int SCALE = 2;
	public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
	public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

	private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

	private MoneyUtils() {
	}

	/** Rounds to 2 decimals; null is treated as zero. */
	public static BigDecimal round(BigDecimal value) {
		return value == null ? ZERO : value.setScale(SCALE, ROUNDING);
	}

	/** {@code unitPrice × quantity}, rounded. */
	public static BigDecimal multiply(BigDecimal unitPrice, int quantity) {
		return round(unitPrice.multiply(BigDecimal.valueOf(quantity)));
	}

	/** {@code percent}% of {@code amount}, rounded (e.g. 10% of 2,660.00 = 266.00). */
	public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
		return round(amount.multiply(percent).movePointLeft(2));
	}

	/**
	 * {@code profit ÷ revenue × 100}, rounded to 2 decimals. Returns null when revenue is zero
	 * (shown as "—" in the UI).
	 */
	public static BigDecimal marginPercent(BigDecimal profit, BigDecimal revenue) {
		if (revenue == null || revenue.signum() == 0) {
			return null;
		}
		return profit.multiply(ONE_HUNDRED).divide(revenue, SCALE, ROUNDING);
	}
}
