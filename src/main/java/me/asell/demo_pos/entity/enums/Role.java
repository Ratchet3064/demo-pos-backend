package me.asell.demo_pos.entity.enums;

public enum Role {
	ADMIN,
	CASHIER;

	/** Spring Security authority name, e.g. {@code ROLE_ADMIN}. */
	public String authority() {
		return "ROLE_" + name();
	}
}
