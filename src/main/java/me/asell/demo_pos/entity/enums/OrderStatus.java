package me.asell.demo_pos.entity.enums;

/** Voided orders are excluded from every report (spec §4.5.6). */
public enum OrderStatus {
	COMPLETED, VOIDED
}
