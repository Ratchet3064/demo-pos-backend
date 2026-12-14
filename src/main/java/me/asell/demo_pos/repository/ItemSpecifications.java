package me.asell.demo_pos.repository;

import java.util.Locale;

import me.asell.demo_pos.entity.Item;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filters for the item list (spec FR-ITEM-1).
 */
public final class ItemSpecifications {

	private static final char ESCAPE = '\\';

	private ItemSpecifications() {
	}

	/** Name or SKU contains the text, case-insensitive. */
	public static Specification<Item> nameOrSkuContains(String text) {
		String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
		return (root, query, cb) -> cb.or(
				cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
				cb.like(cb.lower(root.get("sku")), pattern, ESCAPE));
	}

	public static Specification<Item> hasCategory(String category) {
		String value = category.trim().toLowerCase(Locale.ROOT);
		return (root, query, cb) -> cb.equal(cb.lower(root.get("category")), value);
	}

	public static Specification<Item> isActive(boolean active) {
		return (root, query, cb) -> cb.equal(root.get("active"), active);
	}

	/** Stock at or below the item's reorder level. */
	public static Specification<Item> isLowStock() {
		return (root, query, cb) -> cb.le(root.<Integer>get("stockQuantity"), root.<Integer>get("reorderLevel"));
	}

	private static String escapeLike(String text) {
		return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
