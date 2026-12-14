package me.asell.demo_pos.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.ShopSettingsRequest;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.entity.ShopSettings;
import me.asell.demo_pos.mapper.ShopSettingsMapper;
import me.asell.demo_pos.repository.ShopSettingsRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.ShopSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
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

	@Override
	@Transactional
	public ShopSettingsResponse update(ShopSettingsRequest request) {
		ShopSettings settings = shopSettingsRepository.findFirstByOrderByIdAsc().orElseGet(ShopSettings::new);
		shopSettingsMapper.updateEntity(request, settings);
		ShopSettings saved = shopSettingsRepository.save(settings);
		log.info("Shop settings updated by '{}'", SecurityUtils.currentUser().getUsername());
		return shopSettingsMapper.toResponse(saved);
	}
}
