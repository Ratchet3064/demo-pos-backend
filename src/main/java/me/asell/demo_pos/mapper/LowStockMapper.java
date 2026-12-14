package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.response.LowStockItemResponse;
import me.asell.demo_pos.entity.Item;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = LowStockItemResponse.Status.class)
public interface LowStockMapper {

	@Mapping(target = "shortfall", expression = "java(Math.max(item.getReorderLevel() - item.getStockQuantity(), 0))")
	@Mapping(target = "status", expression = "java(item.getStockQuantity() <= 0 ? Status.OUT_OF_STOCK : Status.LOW)")
	LowStockItemResponse toLowStock(Item item);
}
