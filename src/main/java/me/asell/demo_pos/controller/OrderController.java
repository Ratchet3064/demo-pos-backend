package me.asell.demo_pos.controller;

import java.time.LocalDate;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.CheckoutRequest;
import me.asell.demo_pos.dto.request.OrderFilter;
import me.asell.demo_pos.dto.request.VoidOrderRequest;
import me.asell.demo_pos.dto.response.OrderResponse;
import me.asell.demo_pos.dto.response.OrderSummaryResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;
import me.asell.demo_pos.service.OrderService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Checkout, order list, order details and void (spec §6.5).
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OrderResponse checkout(@Valid @RequestBody CheckoutRequest request) {
		return orderService.checkout(request);
	}

	/** Newest first. A cashier only gets their own orders from today. */
	@GetMapping
	public PageResponse<OrderSummaryResponse> search(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) String orderNumber,
			@RequestParam(required = false) Long customerId,
			@RequestParam(required = false) Long cashierId,
			@RequestParam(required = false) PaymentMethod paymentMethod,
			@RequestParam(required = false) OrderStatus status,
			@PageableDefault(size = 20, sort = { "orderDate", "id" }, direction = Sort.Direction.DESC) Pageable pageable) {
		return orderService.search(
				new OrderFilter(from, to, orderNumber, customerId, cashierId, paymentMethod, status), pageable);
	}

	@GetMapping("/{id}")
	public OrderResponse findById(@PathVariable Long id) {
		return orderService.findById(id);
	}

	@PostMapping("/{id}/void")
	@PreAuthorize("hasRole('ADMIN')")
	public OrderResponse voidOrder(@PathVariable Long id, @Valid @RequestBody VoidOrderRequest request) {
		return orderService.voidOrder(id, request);
	}
}
