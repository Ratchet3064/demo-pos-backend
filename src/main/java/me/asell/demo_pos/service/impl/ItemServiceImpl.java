package me.asell.demo_pos.service.impl;

import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.ItemCreateRequest;
import me.asell.demo_pos.dto.request.ItemFilter;
import me.asell.demo_pos.dto.request.ItemUpdateRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.ItemView;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.exception.DuplicateResourceException;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.ItemMapper;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.ItemSpecifications;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.ItemService;
import me.asell.demo_pos.service.StockService;
import me.asell.demo_pos.util.MoneyUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Item management (spec §4.3). Responses are shaped by role: cashiers never receive cost
 * price, profit or margin, and only see active items.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {

	private final ItemRepository itemRepository;
	private final UserRepository userRepository;
	private final ItemMapper itemMapper;
	private final StockService stockService;

	@Override
	public PageResponse<ItemView> search(ItemFilter filter, Pageable pageable) {
		List<Specification<Item>> specs = new ArrayList<>();
		if (StringUtils.hasText(filter.search())) {
			specs.add(ItemSpecifications.nameOrSkuContains(filter.search()));
		}
		if (StringUtils.hasText(filter.category())) {
			specs.add(ItemSpecifications.hasCategory(filter.category()));
		}
		Boolean active = SecurityUtils.isAdmin() ? filter.active() : Boolean.TRUE;
		if (active != null) {
			specs.add(ItemSpecifications.isActive(active));
		}
		if (filter.lowStock()) {
			specs.add(ItemSpecifications.isLowStock());
		}
		return PageResponse.from(itemRepository.findAll(Specification.allOf(specs), pageable).map(this::toView));
	}

	@Override
	public ItemView findById(Long id) {
		Item item = getItem(id);
		if (!item.isActive() && !SecurityUtils.isAdmin()) {
			throw new ResourceNotFoundException("Item", id);
		}
		return toView(item);
	}

	@Override
	public ItemView findActiveBySku(String sku) {
		return itemRepository.findBySkuIgnoreCaseAndActiveTrue(sku.trim())
				.map(this::toView)
				.orElseThrow(() -> new ResourceNotFoundException("No active item with SKU '" + sku.trim() + "'."));
	}

	@Override
	public List<String> findCategories() {
		return itemRepository.findDistinctCategories();
	}

	@Override
	@Transactional
	public ItemResponse create(ItemCreateRequest request) {
		String sku = request.sku().trim();
		if (itemRepository.existsBySkuIgnoreCase(sku)) {
			throw new DuplicateResourceException("An item with SKU '" + sku + "' already exists.");
		}
		Item item = itemMapper.toEntity(request);
		applyNormalisedFields(item, sku, request.name(), request.category(), request.unit());
		item.setCostPrice(MoneyUtils.round(request.costPrice()));
		item.setSellingPrice(MoneyUtils.round(request.sellingPrice()));
		item.setActive(true);

		Item saved = itemRepository.save(item);
		stockService.recordOpeningStock(saved, userRepository.getReferenceById(SecurityUtils.currentUser().getId()));
		log.info("Item '{}' ({}) created by '{}'", saved.getName(), saved.getSku(),
				SecurityUtils.currentUser().getUsername());
		return itemMapper.toResponse(saved);
	}

	@Override
	@Transactional
	public ItemResponse update(Long id, ItemUpdateRequest request) {
		Item item = getItem(id);
		String sku = request.sku().trim();
		if (itemRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
			throw new DuplicateResourceException("An item with SKU '" + sku + "' already exists.");
		}
		itemMapper.updateEntity(request, item);
		applyNormalisedFields(item, sku, request.name(), request.category(), request.unit());
		item.setCostPrice(MoneyUtils.round(request.costPrice()));
		item.setSellingPrice(MoneyUtils.round(request.sellingPrice()));
		return itemMapper.toResponse(item);
	}

	@Override
	@Transactional
	public void updateStatus(Long id, boolean active) {
		Item item = getItem(id);
		item.setActive(active);
		log.info("Item '{}' ({}) {} by '{}'", item.getName(), item.getSku(), active ? "activated" : "deactivated",
				SecurityUtils.currentUser().getUsername());
	}

	private Item getItem(Long id) {
		return itemRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Item", id));
	}

	private ItemView toView(Item item) {
		return SecurityUtils.isAdmin() ? itemMapper.toResponse(item) : itemMapper.toCashierResponse(item);
	}

	private static void applyNormalisedFields(Item item, String sku, String name, String category, String unit) {
		item.setSku(sku);
		item.setName(name.trim());
		item.setCategory(StringUtils.hasText(category) ? category.trim() : null);
		item.setUnit(StringUtils.hasText(unit) ? unit.trim() : Item.DEFAULT_UNIT);
	}
}
