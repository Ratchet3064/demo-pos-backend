package me.asell.demo_pos.entity.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Why an item's stock changed. SALE and VOID_RETURN are written by checkout and order void;
 * the others are manual adjustments by an admin.
 */
public enum StockMovementType {
	SALE,
	VOID_RETURN,
	RESTOCK,
	DAMAGE,
	CORRECTION;

	/** Types an admin may choose for a manual stock adjustment (spec FR-ITEM-4). */
	public static final Set<StockMovementType> MANUAL = EnumSet.of(RESTOCK, DAMAGE, CORRECTION);
}
