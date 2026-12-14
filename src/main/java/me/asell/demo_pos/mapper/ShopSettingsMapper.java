package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.request.ShopSettingsRequest;
import me.asell.demo_pos.dto.response.ShopSettingsResponse;
import me.asell.demo_pos.entity.ShopSettings;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper
public interface ShopSettingsMapper {

	ShopSettingsResponse toResponse(ShopSettings settings);

	/** Copies every field, nulls included: a cleared address is removed from the bill. */
	void updateEntity(ShopSettingsRequest request, @MappingTarget ShopSettings settings);
}
