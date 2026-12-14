package me.asell.demo_pos.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.ShopSettingsRequest;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.service.ShopSettingsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shop settings (spec §6.7). Any user can read them because every bill prints them; only an
 * ADMIN can change them.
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

	@PutMapping("/shop")
	@PreAuthorize("hasRole('ADMIN')")
	public ShopSettingsResponse updateShop(@Valid @RequestBody ShopSettingsRequest request) {
		return shopSettingsService.update(request);
	}
}
