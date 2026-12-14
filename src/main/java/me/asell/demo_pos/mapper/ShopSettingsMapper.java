package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.entity.ShopSettings;
import org.mapstruct.Mapper;

@Mapper
public interface ShopSettingsMapper {

	ShopSettingsResponse toResponse(ShopSettings settings);
}
