package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.request.ItemCreateRequest;
import me.asell.demo_pos.dto.request.ItemUpdateRequest;
import me.asell.demo_pos.dto.response.ItemCashierResponse;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.util.MoneyUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Text normalisation (trimming, default unit) happens in the service before mapping.
 */
@Mapper(imports = MoneyUtils.class)
public interface ItemMapper {

	@Mapping(target = "unitProfit",
			expression = "java(MoneyUtils.round(item.getSellingPrice().subtract(item.getCostPrice())))")
	@Mapping(target = "marginPercent",
			expression = "java(MoneyUtils.marginPercent(item.getSellingPrice().subtract(item.getCostPrice()), item.getSellingPrice()))")
	ItemResponse toResponse(Item item);

	ItemCashierResponse toCashierResponse(Item item);

	@Mapping(target = "active", ignore = true)
	Item toEntity(ItemCreateRequest request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "stockQuantity", ignore = true)
	@Mapping(target = "active", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void updateEntity(ItemUpdateRequest request, @MappingTarget Item item);
}
