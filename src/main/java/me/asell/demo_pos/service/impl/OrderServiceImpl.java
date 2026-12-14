package me.asell.demo_pos.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.CheckoutLineRequest;
import me.asell.demo_pos.dto.request.CheckoutRequest;
import me.asell.demo_pos.dto.response.OrderResponse;
import me.asell.demo_pos.entity.Customer;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.OrderItem;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;
import me.asell.demo_pos.exception.InsufficientStockException;
import me.asell.demo_pos.exception.OperationNotAllowedException;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.OrderMapper;
import me.asell.demo_pos.repository.CustomerRepository;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.OrderRepository;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.OrderService;
import me.asell.demo_pos.service.StockService;
import me.asell.demo_pos.util.CheckoutCalculator;
import me.asell.demo_pos.util.MoneyUtils;
import me.asell.demo_pos.util.OrderNumberGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checkout and order lookup. Every price and total is calculated here from the database; the
 * client only sends item ids, quantities, the discount and the payment (spec §4.5.4).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

	private final OrderRepository orderRepository;
	private final ItemRepository itemRepository;
	private final CustomerRepository customerRepository;
	private final UserRepository userRepository;
	private final StockService stockService;
	private final OrderNumberGenerator orderNumberGenerator;
	private final OrderMapper orderMapper;
	private final Clock clock;

	@Override
	@Transactional
	public OrderResponse checkout(CheckoutRequest request) {
		// 1. Merge repeated items into one line each, keeping the cart's order.
		Map<Long, Integer> quantities = new LinkedHashMap<>();
		for (CheckoutLineRequest line : request.items()) {
			quantities.merge(line.itemId(), line.quantity(), Integer::sum);
		}

		// 2. Lock the items (in id order) and check each one is for sale and in stock.
		Map<Long, Item> items = itemRepository.findAllByIdInForUpdate(quantities.keySet()).stream()
				.collect(Collectors.toMap(Item::getId, Function.identity()));
		Order order = Order.builder().status(OrderStatus.COMPLETED).build();
		BigDecimal subtotal = MoneyUtils.ZERO;
		BigDecimal totalCost = MoneyUtils.ZERO;
		for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
			Item item = items.get(entry.getKey());
			int quantity = entry.getValue();
			if (item == null) {
				throw new ResourceNotFoundException("Item", entry.getKey());
			}
			if (!item.isActive()) {
				throw new OperationNotAllowedException("'" + item.getName() + "' is no longer for sale.");
			}
			if (item.getStockQuantity() < quantity) {
				throw new InsufficientStockException(item.getName(), item.getStockQuantity(), quantity);
			}

			// 3. Snapshot the current price and cost onto the line.
			OrderItem line = OrderItem.builder()
					.item(item)
					.itemName(item.getName())
					.sku(item.getSku())
					.unitPrice(item.getSellingPrice())
					.unitCost(item.getCostPrice())
					.quantity(quantity)
					.lineTotal(MoneyUtils.multiply(item.getSellingPrice(), quantity))
					.lineCost(MoneyUtils.multiply(item.getCostPrice(), quantity))
					.build();
			order.addLine(line);
			subtotal = subtotal.add(line.getLineTotal());
			totalCost = totalCost.add(line.getLineCost());
		}

		// 4. Discount and payment rules.
		BigDecimal discountAmount = CheckoutCalculator.discountAmount(subtotal, request.discountType(),
				request.discountValue());
		BigDecimal total = subtotal.subtract(discountAmount);
		order.setSubtotal(subtotal);
		order.setDiscountType(request.discountType());
		order.setDiscountValue(switch (request.discountType()) {
			case NONE -> MoneyUtils.ZERO;
			case PERCENTAGE, FIXED -> MoneyUtils.round(request.discountValue());
		});
		order.setDiscountAmount(discountAmount);
		order.setDiscountNote(request.discountType() == DiscountType.NONE ? null : request.discountNote());
		order.setTotal(total);
		order.setTotalCost(totalCost);
		order.setProfit(total.subtract(totalCost));
		order.setPaymentMethod(request.paymentMethod());
		if (request.paymentMethod() == PaymentMethod.CASH) {
			order.setChangeAmount(CheckoutCalculator.change(total, request.amountTendered()));
			order.setAmountTendered(MoneyUtils.round(request.amountTendered()));
		} else {
			order.setCardReference(request.cardReference());
		}

		order.setCustomer(findCustomerForSale(request.customerId()));
		User cashier = userRepository.getReferenceById(SecurityUtils.currentUser().getId());
		order.setCashier(cashier);

		// 5. Order number and date, then save and take the stock (SALE movements).
		// Whole seconds: MySQL DATETIME would round fractions, possibly into the next day.
		LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
		order.setOrderDate(now);
		order.setOrderNumber(orderNumberGenerator.next(now.toLocalDate()));
		Order saved = orderRepository.save(order);
		stockService.decrementForSale(saved, cashier);

		log.info("Order {} by '{}': {} units, total {}, discount {}, {}", saved.getOrderNumber(),
				SecurityUtils.currentUser().getUsername(), saved.getItemCount(), saved.getTotal(),
				saved.getDiscountAmount(), saved.getPaymentMethod());
		return toView(saved);
	}

	@Override
	public OrderResponse findById(Long id) {
		Order order = orderRepository.findWithDetailsById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Order", id));
		if (!SecurityUtils.isAdmin() && !order.getCashier().getId().equals(SecurityUtils.currentUser().getId())) {
			throw new ResourceNotFoundException("Order", id);
		}
		return toView(order);
	}

	private Customer findCustomerForSale(Long customerId) {
		if (customerId == null) {
			return null; // walk-in customer
		}
		Customer customer = customerRepository.findById(customerId)
				.orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
		if (!customer.isActive()) {
			throw new OperationNotAllowedException("Customer '" + customer.getName() + "' is inactive.");
		}
		return customer;
	}

	private OrderResponse toView(Order order) {
		OrderResponse response = orderMapper.toResponse(order);
		return SecurityUtils.isAdmin() ? response : response.withoutCostData();
	}
}
