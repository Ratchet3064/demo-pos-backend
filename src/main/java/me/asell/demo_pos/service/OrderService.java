package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.CheckoutRequest;
import me.asell.demo_pos.dto.request.OrderFilter;
import me.asell.demo_pos.dto.request.VoidOrderRequest;
import me.asell.demo_pos.dto.response.OrderResponse;
import me.asell.demo_pos.dto.response.OrderSummaryResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface OrderService {

	/** Checkout (spec §4.5.5): one transaction that saves the order and takes the stock. */
	OrderResponse checkout(CheckoutRequest request);

	/** Full order (bill data). Cashiers can only open their own orders. */
	OrderResponse findById(Long id);

	/**
	 * Order list, newest first by default (spec FR-ORD-1). A cashier only gets their own orders
	 * from today, whatever the filter says.
	 */
	PageResponse<OrderSummaryResponse> search(OrderFilter filter, Pageable pageable);

	/** A customer's orders, completed and voided, for the customer page (spec FR-CUST-2). */
	PageResponse<OrderSummaryResponse> findByCustomer(Long customerId, Pageable pageable);

	/** Admin void (spec FR-ORD-3): marks the order VOIDED and returns its stock. */
	OrderResponse voidOrder(Long id, VoidOrderRequest request);
}
