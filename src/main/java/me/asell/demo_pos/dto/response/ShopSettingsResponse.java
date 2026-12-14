package me.asell.demo_pos.dto.response;

public record ShopSettingsResponse(
		String shopName,
		String address,
		String phone,
		String receiptFooter) {
}
