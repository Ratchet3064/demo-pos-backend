package me.asell.demo_pos.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.CustomerRequest;
import me.asell.demo_pos.dto.request.StatusUpdateRequest;
import me.asell.demo_pos.dto.response.CustomerDetailResponse;
import me.asell.demo_pos.dto.response.CustomerResponse;
import me.asell.demo_pos.dto.response.OrderSummaryResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.service.CustomerService;
import me.asell.demo_pos.service.OrderService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customers (spec §4.4, §6.4). Any logged-in user can view, create and edit; deactivating is
 * admin-only.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

	private final CustomerService customerService;
	private final OrderService orderService;

	@GetMapping
	public PageResponse<CustomerResponse> search(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) Boolean active,
			@PageableDefault(size = 20, sort = "name") Pageable pageable) {
		return customerService.search(search, active, pageable);
	}

	@GetMapping("/{id}")
	public CustomerDetailResponse findById(@PathVariable Long id) {
		return customerService.findById(id);
	}

	/** The customer's orders, newest first (completed and voided). */
	@GetMapping("/{id}/orders")
	public PageResponse<OrderSummaryResponse> orders(@PathVariable Long id,
			@PageableDefault(size = 10, sort = { "orderDate", "id" }, direction = Sort.Direction.DESC) Pageable pageable) {
		return orderService.findByCustomer(id, pageable);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
		return customerService.create(request);
	}

	@PutMapping("/{id}")
	public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
		return customerService.update(id, request);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
		customerService.updateStatus(id, request.active());
	}
}
