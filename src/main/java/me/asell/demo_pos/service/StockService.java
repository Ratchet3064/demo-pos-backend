package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.StockAdjustmentRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.dto.response.StockMovementResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.User;
import org.springframework.data.domain.Pageable;

/**
 * The only place that changes item stock. Every change is written to the stock movement log.
 */
public interface StockService {

	/** Manual RESTOCK / DAMAGE / CORRECTION by an admin (spec FR-ITEM-4). */
	ItemResponse adjust(Long itemId, StockAdjustmentRequest request);

	/** Logs the opening stock of a newly created item. */
	void recordOpeningStock(Item item, User performedBy);

	PageResponse<StockMovementResponse> findMovements(Long itemId, Pageable pageable);
}
