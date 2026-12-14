package me.asell.demo_pos.dto.response;

/**
 * An item as returned to the current user: {@link ItemResponse} for ADMIN (with cost, profit and
 * margin), {@link ItemCashierResponse} for CASHIER (without them, spec §3 security rule).
 */
public sealed interface ItemView permits ItemResponse, ItemCashierResponse {
}
