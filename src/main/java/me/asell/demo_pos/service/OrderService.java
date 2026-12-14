package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.CheckoutRequest;
import me.asell.demo_pos.dto.response.OrderResponse;

public interface OrderService {

	/** Checkout (spec §4.5.5): one transaction that saves the order and takes the stock. */
	OrderResponse checkout(CheckoutRequest request);

	/** Full order (bill data). Cashiers can only open their own orders. */
	OrderResponse findById(Long id);
}
