package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.ShopSettingsRequest;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;

public interface ShopSettingsService {

	/** Shop name, address, phone and bill footer (needed by every user to print bills). */
	ShopSettingsResponse get();

	/** Saves the single settings record, creating it the first time (admin only). */
	ShopSettingsResponse update(ShopSettingsRequest request);
}
