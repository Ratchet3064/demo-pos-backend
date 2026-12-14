package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.CustomerRequest;
import me.asell.demo_pos.dto.response.CustomerDetailResponse;
import me.asell.demo_pos.dto.response.CustomerResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CustomerService {

	PageResponse<CustomerResponse> search(String search, Boolean active, Pageable pageable);

	CustomerDetailResponse findById(Long id);

	CustomerResponse create(CustomerRequest request);

	CustomerResponse update(Long id, CustomerRequest request);

	void updateStatus(Long id, boolean active);
}
