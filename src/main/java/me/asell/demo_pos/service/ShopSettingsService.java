package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.response.ShopSettingsResponse;

public interface ShopSettingsService {

	/** Shop name, address, phone and bill footer (needed by every user to print bills). */
	ShopSettingsResponse get();
}
