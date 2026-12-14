package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Shop details printed on every bill (spec §4.10). Text is trimmed; blank optional fields
 * become null so they are left off the bill.
 */
public record ShopSettingsRequest(
		@NotBlank @Size(max = 100) String shopName,
		@Size(max = 255) String address,
		@Size(max = 20) String phone,
		@Size(max = 255) String receiptFooter) {

	public ShopSettingsRequest {
		shopName = shopName == null ? null : shopName.trim();
		address = blankToNull(address);
		phone = blankToNull(phone);
		receiptFooter = blankToNull(receiptFooter);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
