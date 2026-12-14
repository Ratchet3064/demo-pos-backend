package me.asell.demo_pos.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.StockAdjustmentRequest;
import me.asell.demo_pos.dto.response.ItemResponse;
import me.asell.demo_pos.dto.response.PageResponse;
import me.asell.demo_pos.dto.response.StockMovementResponse;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.OrderItem;
import me.asell.demo_pos.entity.StockMovement;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.StockMovementType;
import me.asell.demo_pos.exception.InsufficientStockException;
import me.asell.demo_pos.exception.InvalidStockAdjustmentException;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.ItemMapper;
import me.asell.demo_pos.mapper.StockMovementMapper;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.StockMovementRepository;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.StockService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockServiceImpl implements StockService {

	static final String OPENING_STOCK_REFERENCE = "Opening stock";

	private final ItemRepository itemRepository;
	private final StockMovementRepository stockMovementRepository;
	private final UserRepository userRepository;
	private final ItemMapper itemMapper;
	private final StockMovementMapper stockMovementMapper;

	@Override
	@Transactional
	public ItemResponse adjust(Long itemId, StockAdjustmentRequest request) {
		validateAdjustment(request.type(), request.changeQty());

		Item item = itemRepository.findByIdForUpdate(itemId)
				.orElseThrow(() -> new ResourceNotFoundException("Item", itemId));
		int newQuantity = item.getStockQuantity() + request.changeQty();
		if (newQuantity < 0) {
			throw new InsufficientStockException(item.getName(), item.getStockQuantity(), -request.changeQty());
		}
		item.setStockQuantity(newQuantity);

		User currentUser = userRepository.getReferenceById(SecurityUtils.currentUser().getId());
		String note = StringUtils.hasText(request.note()) ? request.note().trim() : null;
		record(item, request.changeQty(), request.type(), note, currentUser);

		log.info("Stock of '{}' ({}) changed by {} [{}] to {} by '{}'", item.getName(), item.getSku(),
				request.changeQty(), request.type(), newQuantity, SecurityUtils.currentUser().getUsername());
		return itemMapper.toResponse(item);
	}

	@Override
	@Transactional
	public void recordOpeningStock(Item item, User performedBy) {
		if (item.getStockQuantity() > 0) {
			record(item, item.getStockQuantity(), StockMovementType.RESTOCK, OPENING_STOCK_REFERENCE, performedBy);
		}
	}

	@Override
	@Transactional
	public void decrementForSale(Order order, User cashier) {
		for (OrderItem line : order.getLines()) {
			Item item = line.getItem();
			int newQuantity = item.getStockQuantity() - line.getQuantity();
			if (newQuantity < 0) {
				throw new InsufficientStockException(item.getName(), item.getStockQuantity(), line.getQuantity());
			}
			item.setStockQuantity(newQuantity);
			record(item, -line.getQuantity(), StockMovementType.SALE, order.getOrderNumber(), cashier);
		}
	}

	@Override
	@Transactional
	public void restoreForVoid(Order order, User performedBy) {
		for (OrderItem line : order.getLines()) {
			Item item = line.getItem();
			item.setStockQuantity(item.getStockQuantity() + line.getQuantity());
			record(item, line.getQuantity(), StockMovementType.VOID_RETURN, order.getOrderNumber(), performedBy);
		}
	}

	@Override
	public PageResponse<StockMovementResponse> findMovements(Long itemId, Pageable pageable) {
		if (!itemRepository.existsById(itemId)) {
			throw new ResourceNotFoundException("Item", itemId);
		}
		return PageResponse.from(stockMovementRepository.findByItemId(itemId, pageable)
				.map(stockMovementMapper::toResponse));
	}

	private void record(Item item, int changeQty, StockMovementType type, String reference, User user) {
		stockMovementRepository.save(StockMovement.builder()
				.item(item)
				.changeQty(changeQty)
				.balanceAfter(item.getStockQuantity())
				.type(type)
				.reference(reference)
				.user(user)
				.build());
	}

	private static void validateAdjustment(StockMovementType type, int changeQty) {
		if (!StockMovementType.MANUAL.contains(type)) {
			throw new InvalidStockAdjustmentException(
					"Type " + type + " is recorded automatically and cannot be used for a manual adjustment.");
		}
		if (changeQty == 0) {
			throw new InvalidStockAdjustmentException("The quantity change cannot be zero.");
		}
		if (type == StockMovementType.RESTOCK && changeQty < 0) {
			throw new InvalidStockAdjustmentException("A restock must add stock (positive quantity).");
		}
		if (type == StockMovementType.DAMAGE && changeQty > 0) {
			throw new InvalidStockAdjustmentException("A damage write-off must remove stock (negative quantity).");
		}
	}
}
