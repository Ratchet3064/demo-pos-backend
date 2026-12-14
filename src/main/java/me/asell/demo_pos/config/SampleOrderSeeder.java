package me.asell.demo_pos.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.entity.Customer;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.OrderItem;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;
import me.asell.demo_pos.entity.enums.Role;
import me.asell.demo_pos.repository.CustomerRepository;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.OrderRepository;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.util.CheckoutCalculator;
import me.asell.demo_pos.util.MoneyUtils;
import me.asell.demo_pos.util.OrderNumberGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * About 60 days of sample sales (spec §9), so the reports show data right away. Built like a
 * real checkout (price snapshots, discounts, cash change, order numbers), including some
 * discounted and some voided orders. Runs only while the database has no order history (no
 * order older than a few days), skips days that already have orders, and is repeatable thanks
 * to a fixed random seed.
 *
 * <p>Stock levels are left alone: the seeded items' stock counts are taken as what is on the
 * shelf after this history.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SampleOrderSeeder {

	private static final int DAYS = 60;
	private static final String[] VOID_REASONS = { "Entered by mistake", "Customer returned the items",
			"Wrong items rung up" };

	private final OrderRepository orderRepository;
	private final ItemRepository itemRepository;
	private final CustomerRepository customerRepository;
	private final UserRepository userRepository;
	private final OrderNumberGenerator orderNumberGenerator;
	private final Clock clock;

	@Value("${app.seed.sample-orders:true}")
	private boolean enabled;

	@Transactional(propagation = Propagation.MANDATORY)
	public void seed() {
		LocalDate today = LocalDate.now(clock);
		if (!enabled || orderRepository.existsByOrderDateBefore(today.minusDays(3).atStartOfDay())) {
			return;
		}
		List<Item> items = itemRepository.findAll().stream().filter(Item::isActive).toList();
		List<Customer> customers = customerRepository.findAll().stream().filter(Customer::isActive).toList();
		User admin = userByRole(Role.ADMIN);
		User cashier = userByRole(Role.CASHIER);
		if (items.size() < 4 || admin == null) {
			log.warn("Not enough demo items or no admin user; skipping sample orders.");
			return;
		}
		if (cashier == null) {
			cashier = admin;
		}

		Random random = new Random(2026);
		int created = 0;
		for (LocalDate day = today.minusDays(DAYS); day.isBefore(today); day = day.plusDays(1)) {
			if (orderRepository.existsByOrderDateGreaterThanEqualAndOrderDateLessThan(day.atStartOfDay(),
					day.plusDays(1).atStartOfDay())) {
				continue;
			}
			boolean weekend = day.getDayOfWeek().getValue() >= 6;
			int count = 3 + random.nextInt(weekend ? 8 : 6);
			List<LocalDateTime> times = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				// 08:30 to 20:59, whole seconds; sorted so order numbers follow the clock
				times.add(day.atTime(LocalTime.of(8, 30)).plusSeconds(random.nextInt(12 * 3600 + 29 * 60)));
			}
			Collections.sort(times);
			for (LocalDateTime time : times) {
				User seller = random.nextInt(10) < 7 ? cashier : admin;
				Customer customer = !customers.isEmpty() && random.nextInt(10) < 4
						? customers.get(random.nextInt(customers.size()))
						: null;
				orderRepository.save(sampleOrder(random, time, items, customer, seller, admin));
				created++;
			}
		}
		log.info("Created {} sample orders for the last {} days.", created, DAYS);
	}

	private Order sampleOrder(Random random, LocalDateTime time, List<Item> items, Customer customer, User seller,
			User admin) {
		Order order = Order.builder().status(OrderStatus.COMPLETED).build();
		List<Item> shuffled = new ArrayList<>(items);
		Collections.shuffle(shuffled, random);
		int lineCount = 1 + random.nextInt(4);
		BigDecimal subtotal = MoneyUtils.ZERO;
		BigDecimal totalCost = MoneyUtils.ZERO;
		for (Item item : shuffled.subList(0, lineCount)) {
			int quantity = 1 + random.nextInt(item.getSellingPrice().compareTo(BigDecimal.valueOf(500)) > 0 ? 2 : 4);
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

		DiscountType discountType = DiscountType.NONE;
		BigDecimal discountValue = MoneyUtils.ZERO;
		String note = null;
		int roll = random.nextInt(100);
		if (roll < 15) {
			discountType = DiscountType.PERCENTAGE;
			discountValue = BigDecimal.valueOf(random.nextBoolean() ? 5 : 10).setScale(2);
			note = "Loyal customer";
		} else if (roll < 22 && subtotal.compareTo(BigDecimal.valueOf(1000)) > 0) {
			discountType = DiscountType.FIXED;
			discountValue = BigDecimal.valueOf(random.nextBoolean() ? 50 : 100).setScale(2);
			note = "Promotion";
		}
		BigDecimal discountAmount = CheckoutCalculator.discountAmount(subtotal, discountType, discountValue);
		BigDecimal total = subtotal.subtract(discountAmount);

		order.setSubtotal(subtotal);
		order.setDiscountType(discountType);
		order.setDiscountValue(discountValue);
		order.setDiscountAmount(discountAmount);
		order.setDiscountNote(note);
		order.setTotal(total);
		order.setTotalCost(totalCost);
		order.setProfit(total.subtract(totalCost));
		if (random.nextInt(10) < 6) {
			// Cash, paid with notes up to the next Rs. 500
			BigDecimal tendered = total.divide(BigDecimal.valueOf(500), 0, RoundingMode.CEILING)
					.multiply(BigDecimal.valueOf(500)).setScale(2);
			order.setPaymentMethod(PaymentMethod.CASH);
			order.setAmountTendered(tendered);
			order.setChangeAmount(CheckoutCalculator.change(total, tendered));
		} else {
			order.setPaymentMethod(PaymentMethod.CARD);
			order.setCardReference(String.format("%04d", random.nextInt(10000)));
		}
		order.setCustomer(customer);
		order.setCashier(seller);
		order.setOrderDate(time);
		order.setOrderNumber(orderNumberGenerator.next(time.toLocalDate()));

		if (random.nextInt(100) < 4) {
			order.setStatus(OrderStatus.VOIDED);
			order.setVoidedBy(admin);
			order.setVoidedAt(time.plusMinutes(5 + random.nextInt(30)));
			order.setVoidReason(VOID_REASONS[random.nextInt(VOID_REASONS.length)]);
		}
		return order;
	}

	private User userByRole(Role role) {
		return userRepository.findAll().stream()
				.filter(u -> u.getRole() == role && u.isActive())
				.findFirst()
				.orElse(null);
	}
}
