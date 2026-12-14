package me.asell.demo_pos.service;

import java.util.List;

import me.asell.demo_pos.dto.request.ItemCreateRequest;
import me.asell.demo_pos.dto.request.ItemFilter;
import me.asell.demo_pos.dto.request.ItemUpdateRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.ItemView;
import me.asell.demo_pos.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface ItemService {

	PageResponse<ItemView> search(ItemFilter filter, Pageable pageable);

	ItemView findById(Long id);

	/** Barcode / SKU lookup for the POS screen: active items only. */
	ItemView findActiveBySku(String sku);

	List<String> findCategories();

	ItemResponse create(ItemCreateRequest request);

	ItemResponse update(Long id, ItemUpdateRequest request);

	void updateStatus(Long id, boolean active);
}
