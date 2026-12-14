package me.asell.demo_pos.service.impl;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.entity.ShopSettings;
import me.asell.demo_pos.mapper.ShopSettingsMapper;
import me.asell.demo_pos.repository.ShopSettingsRepository;
import me.asell.demo_pos.service.ShopSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopSettingsServiceImpl implements ShopSettingsService {

	/** Used until an admin saves the settings (or when demo data is turned off). */
	static final ShopSettings DEFAULTS = ShopSettings.builder().shopName("My Shop").build();

	private final ShopSettingsRepository shopSettingsRepository;
	private final ShopSettingsMapper shopSettingsMapper;

	@Override
	public ShopSettingsResponse get() {
		return shopSettingsMapper.toResponse(shopSettingsRepository.findFirstByOrderByIdAsc().orElse(DEFAULTS));
	}
}
