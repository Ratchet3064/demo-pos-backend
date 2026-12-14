package me.asell.demo_pos.repository;

import java.util.Locale;

import me.asell.demo_pos.entity.Customer;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filters for the customer list (spec FR-CUST-1).
 */
public final class CustomerSpecifications {

	private static final char ESCAPE = '\\';

	private CustomerSpecifications() {
	}

	/** Name or phone contains the text, case-insensitive. Spaces and dashes in a phone search are ignored. */
	public static Specification<Customer> nameOrPhoneContains(String text) {
		String trimmed = text.trim().toLowerCase(Locale.ROOT);
		String namePattern = "%" + escapeLike(trimmed) + "%";
		String digits = trimmed.replaceAll("[\\s-]", "");
		String phonePattern = "%" + escapeLike(digits) + "%";
		return (root, query, cb) -> cb.or(
				cb.like(cb.lower(root.get("name")), namePattern, ESCAPE),
				cb.like(root.get("phone"), phonePattern, ESCAPE));
	}

	public static Specification<Customer> isActive(boolean active) {
		return (root, query, cb) -> cb.equal(root.get("active"), active);
	}

	private static String escapeLike(String text) {
		return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
