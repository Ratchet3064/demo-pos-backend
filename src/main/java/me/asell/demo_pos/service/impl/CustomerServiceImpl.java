package me.asell.demo_pos.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.CustomerRequest;
import me.asell.demo_pos.dto.response.CustomerDetailResponse;
import me.asell.demo_pos.dto.response.CustomerResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.entity.Customer;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.exception.DuplicateResourceException;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.CustomerMapper;
import me.asell.demo_pos.repository.CustomerRepository;
import me.asell.demo_pos.repository.CustomerSpecifications;
import me.asell.demo_pos.repository.OrderRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.CustomerService;
import me.asell.demo_pos.util.MoneyUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Customer management (spec §4.4). Any user can view, create and edit customers; only admins
 * can deactivate them or see inactive ones.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

	private final CustomerRepository customerRepository;
	private final CustomerMapper customerMapper;
	private final OrderRepository orderRepository;

	@Override
	public PageResponse<CustomerResponse> search(String search, Boolean active, Pageable pageable) {
		List<Specification<Customer>> specs = new ArrayList<>();
		if (StringUtils.hasText(search)) {
			specs.add(CustomerSpecifications.nameOrPhoneContains(search));
		}
		Boolean activeFilter = SecurityUtils.isAdmin() ? active : Boolean.TRUE;
		if (activeFilter != null) {
			specs.add(CustomerSpecifications.isActive(activeFilter));
		}
		return PageResponse.from(
				customerRepository.findAll(Specification.allOf(specs), pageable).map(customerMapper::toResponse));
	}

	@Override
	public CustomerDetailResponse findById(Long id) {
		Customer customer = getVisibleCustomer(id);
		long orderCount = orderRepository.countByCustomerIdAndStatus(id, OrderStatus.COMPLETED);
		BigDecimal totalSpent = MoneyUtils.round(orderRepository.sumTotalByCustomerIdAndStatus(id, OrderStatus.COMPLETED));
		return customerMapper.toDetailResponse(customer, orderCount, totalSpent);
	}

	@Override
	@Transactional
	public CustomerResponse create(CustomerRequest request) {
		if (customerRepository.existsByPhone(request.phone())) {
			throw duplicatePhone(request.phone());
		}
		Customer customer = customerMapper.toEntity(request);
		customer.setActive(true);

		Customer saved = customerRepository.save(customer);
		log.info("Customer {} created by '{}'", saved.getId(), SecurityUtils.currentUser().getUsername());
		return customerMapper.toResponse(saved);
	}

	@Override
	@Transactional
	public CustomerResponse update(Long id, CustomerRequest request) {
		Customer customer = getVisibleCustomer(id);
		if (customerRepository.existsByPhoneAndIdNot(request.phone(), id)) {
			throw duplicatePhone(request.phone());
		}
		customerMapper.updateEntity(request, customer);
		return customerMapper.toResponse(customer);
	}

	@Override
	@Transactional
	public void updateStatus(Long id, boolean active) {
		Customer customer = getCustomer(id);
		customer.setActive(active);
		log.info("Customer {} {} by '{}'", id, active ? "activated" : "deactivated",
				SecurityUtils.currentUser().getUsername());
	}

	private Customer getCustomer(Long id) {
		return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
	}

	/** Cashiers cannot see or edit inactive customers. */
	private Customer getVisibleCustomer(Long id) {
		Customer customer = getCustomer(id);
		if (!customer.isActive() && !SecurityUtils.isAdmin()) {
			throw new ResourceNotFoundException("Customer", id);
		}
		return customer;
	}

	private static DuplicateResourceException duplicatePhone(String phone) {
		return new DuplicateResourceException("A customer with phone " + phone + " already exists.");
	}

}
