package me.asell.demo_pos.controller;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.ItemCreateRequest;
import me.asell.demo_pos.dto.request.ItemFilter;
import me.asell.demo_pos.dto.request.ItemUpdateRequest;
import me.asell.demo_pos.dto.request.StatusUpdateRequest;
import me.asell.demo_pos.dto.request.StockAdjustmentRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.ItemView;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.dto.response.StockMovementResponse;
import me.asell.demo_pos.service.ItemService;
import me.asell.demo_pos.service.StockService;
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
 * Items and stock (spec §4.3, §6.3). Reads are open to any logged-in user (cost fields are
 * removed for cashiers); changes are admin-only.
 */
@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

	private static final String ADMIN = "hasRole('ADMIN')";

	private final ItemService itemService;
	private final StockService stockService;

	@GetMapping
	public PageResponse<ItemView> search(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "false") boolean lowStock,
			@PageableDefault(size = 20, sort = "name") Pageable pageable) {
		return itemService.search(new ItemFilter(search, category, active, lowStock), pageable);
	}

	@GetMapping("/categories")
	public List<String> categories() {
		return itemService.findCategories();
	}

	@GetMapping("/sku/{sku}")
	public ItemView findBySku(@PathVariable String sku) {
		return itemService.findActiveBySku(sku);
	}

	@GetMapping("/{id}")
	public ItemView findById(@PathVariable Long id) {
		return itemService.findById(id);
	}

	@PostMapping
	@PreAuthorize(ADMIN)
	@ResponseStatus(HttpStatus.CREATED)
	public ItemResponse create(@Valid @RequestBody ItemCreateRequest request) {
		return itemService.create(request);
	}

	@PutMapping("/{id}")
	@PreAuthorize(ADMIN)
	public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemUpdateRequest request) {
		return itemService.update(id, request);
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize(ADMIN)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
		itemService.updateStatus(id, request.active());
	}

	@PostMapping("/{id}/stock-adjustments")
	@PreAuthorize(ADMIN)
	public ItemResponse adjustStock(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequest request) {
		return stockService.adjust(id, request);
	}

	@GetMapping("/{id}/stock-movements")
	@PreAuthorize(ADMIN)
	public PageResponse<StockMovementResponse> stockMovements(@PathVariable Long id,
			@PageableDefault(size = 20, sort = { "createdAt", "id" }, direction = Sort.Direction.DESC) Pageable pageable) {
		return stockService.findMovements(id, pageable);
	}
}
