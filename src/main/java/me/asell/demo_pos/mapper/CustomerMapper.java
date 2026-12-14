package me.asell.demo_pos.mapper;

import java.math.BigDecimal;

import me.asell.demo_pos.dto.request.CustomerRequest;
import me.asell.demo_pos.dto.response.CustomerDetailResponse;
import me.asell.demo_pos.dto.response.CustomerResponse;
import me.asell.demo_pos.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * {@link CustomerRequest} trims its own text, so requests map straight onto the entity.
 */
@Mapper
public interface CustomerMapper {

	CustomerResponse toResponse(Customer customer);

	CustomerDetailResponse toDetailResponse(Customer customer, long orderCount, BigDecimal totalSpent);

	@Mapping(target = "active", ignore = true)
	Customer toEntity(CustomerRequest request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "active", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void updateEntity(CustomerRequest request, @MappingTarget Customer customer);
}
