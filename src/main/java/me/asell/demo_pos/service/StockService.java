package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.StockAdjustmentRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.dto.response.StockMovementResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.Order;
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

	/**
	 * Takes the sold quantities out of stock and logs a SALE movement per line, referencing the
	 * order number. The order's items must already be locked by the caller.
	 */
	void decrementForSale(Order order, User cashier);

	/**
	 * Puts a voided order's quantities back into stock and logs a VOID_RETURN movement per line.
	 * The order's items must already be locked by the caller.
	 */
	void restoreForVoid(Order order, User performedBy);

	PageResponse<StockMovementResponse> findMovements(Long itemId, Pageable pageable);
}
