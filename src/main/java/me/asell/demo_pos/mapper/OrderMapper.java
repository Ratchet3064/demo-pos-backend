package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.response.OrderLineResponse;
import me.asell.demo_pos.dto.response.OrderResponse;
import me.asell.demo_pos.dto.response.OrderSummaryResponse;
import me.asell.demo_pos.entity.Customer;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.OrderItem;
import me.asell.demo_pos.util.MoneyUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Copies stored order values; nothing is recalculated here except the margin %.
 * Role-based removal of cost data happens in the service.
 */
@Mapper(imports = MoneyUtils.class)
public interface OrderMapper {

	@Mapping(target = "cashierName", source = "cashier.fullName")
	@Mapping(target = "voidedByName", source = "voidedBy.fullName")
	@Mapping(target = "marginPercent", expression = "java(MoneyUtils.marginPercent(order.getProfit(), order.getTotal()))")
	OrderResponse toResponse(Order order);

	@Mapping(target = "customerId", source = "customer.id")
	@Mapping(target = "customerName", source = "customer.name")
	@Mapping(target = "cashierName", source = "cashier.fullName")
	OrderSummaryResponse toSummary(Order order);

	@Mapping(target = "itemId", source = "item.id")
	OrderLineResponse toLineResponse(OrderItem line);

	OrderResponse.CustomerRef toCustomerRef(Customer customer);
}
