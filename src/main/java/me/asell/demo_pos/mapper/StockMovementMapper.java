package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.response.StockMovementResponse;
import me.asell.demo_pos.entity.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface StockMovementMapper {

	@Mapping(target = "performedBy", source = "user.fullName")
	StockMovementResponse toResponse(StockMovement movement);
}
