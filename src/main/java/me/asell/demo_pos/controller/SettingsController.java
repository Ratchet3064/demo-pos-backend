package me.asell.demo_pos.controller;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.service.ShopSettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shop settings (spec §6.7). Any user can read them because every bill prints them.
 * Editing ({@code PUT /shop}, admin) is added by the settings feature.
 */
@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

	private final ShopSettingsService shopSettingsService;

	@GetMapping("/shop")
	public ShopSettingsResponse shop() {
		return shopSettingsService.get();
	}
}
