package me.asell.demo_pos.config;

import java.math.BigDecimal;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.entity.Customer;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.ShopSettings;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.Role;
import me.asell.demo_pos.repository.CustomerRepository;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.ShopSettingsRepository;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.service.StockService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads demo data on first start (spec §9). Each section runs only when its table is empty;
 * sample order history only while there is no order history (see {@link SampleOrderSeeder}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

	private final UserRepository userRepository;
	private final ItemRepository itemRepository;
	private final CustomerRepository customerRepository;
	private final ShopSettingsRepository shopSettingsRepository;
	private final StockService stockService;
	private final PasswordEncoder passwordEncoder;
	private final SampleOrderSeeder sampleOrderSeeder;

	@Override
	@Transactional
	public void run(String... args) {
		seedUsers();
		seedShopSettings();
		seedItems();
		seedCustomers();
		sampleOrderSeeder.seed();
	}

	private void seedShopSettings() {
		if (shopSettingsRepository.count() > 0) {
			return;
		}
		shopSettingsRepository.save(ShopSettings.builder()
				.shopName("Demo Retail Shop")
				.address("No. 25, Galle Road, Colombo 03")
				.phone("011 234 5678")
				.receiptFooter("Thank you! Come again.")
				.build());
		log.info("Created demo shop settings.");
	}

	private void seedCustomers() {
		if (customerRepository.count() > 0) {
			return;
		}
		List<Customer> customers = List.of(
				customer("Kamal Silva", "0771234567", "kamal.silva@example.com", "12 Galle Road, Colombo 03"),
				customer("Nimali Perera", "0712345678", "nimali.p@example.com", "45 Kandy Road, Kadawatha"),
				customer("Ruwan Fernando", "0759876543", null, "8 Temple Lane, Negombo"),
				customer("Dilani Jayasinghe", "0764567890", "dilani.j@example.com", null),
				customer("Sunil Bandara", "0787654321", null, null),
				customer("Ayesha Rahman", "0723456789", "ayesha.r@example.com", "22 Marine Drive, Wellawatte"),
				customer("Tharindu Wickramasinghe", "0701122334", null, "5 Lake View, Kurunegala"),
				customer("Shanika de Silva", "0778899001", "shanika.ds@example.com", "101 Hill Street, Dehiwala"),
				customer("Pradeep Kumara", "0745566778", null, null),
				customer("Malini Gunawardena", "0112345678", "malini.g@example.com", "3 Flower Road, Colombo 07"));
		customerRepository.saveAll(customers);
		log.info("Created {} demo customers.", customers.size());
	}

	private static Customer customer(String name, String phone, String email, String address) {
		return Customer.builder().name(name).phone(phone).email(email).address(address).build();
	}

	private void seedUsers() {
		if (userRepository.count() > 0) {
			return;
		}
		userRepository.save(user("System Administrator", "admin", "admin123", Role.ADMIN));
		userRepository.save(user("Demo Cashier", "cashier", "cashier123", Role.CASHIER));
		log.warn("Created demo users 'admin' and 'cashier' with default passwords. Change them before real use.");
	}

	private User user(String fullName, String username, String rawPassword, Role role) {
		return User.builder()
				.fullName(fullName)
				.username(username)
				.passwordHash(passwordEncoder.encode(rawPassword))
				.role(role)
				.build();
	}

	private void seedItems() {
		if (itemRepository.count() > 0) {
			return;
		}
		User admin = userRepository.findAll().stream()
				.filter(u -> u.getRole() == Role.ADMIN)
				.findFirst()
				.orElse(null);
		if (admin == null) {
			log.warn("No admin user found; skipping demo items.");
			return;
		}

		// sku, name, category, unit, cost, selling, stock, reorder level
		List<Item> items = List.of(
				item("GRC-001", "Anchor Milk Powder 400g", "Groceries", "pcs", "1020.00", "1150.00", 40, 10),
				item("GRC-002", "Samba Rice 5kg", "Groceries", "pack", "1250.00", "1450.00", 25, 8),
				item("GRC-003", "White Sugar 1kg", "Groceries", "pack", "245.00", "290.00", 60, 15),
				item("GRC-004", "Red Dhal 1kg", "Groceries", "pack", "330.00", "395.00", 8, 10),
				item("GRC-005", "Wheat Flour 1kg", "Groceries", "pack", "190.00", "230.00", 50, 15),
				item("BEV-001", "Cola 1.5L", "Beverages", "bottle", "380.00", "450.00", 48, 12),
				item("BEV-002", "Ginger Beer 1L", "Beverages", "bottle", "260.00", "320.00", 5, 12),
				item("BEV-003", "Mineral Water 1.5L", "Beverages", "bottle", "90.00", "130.00", 120, 24),
				item("BEV-004", "Orange Juice 1L", "Beverages", "pcs", "480.00", "560.00", 0, 6),
				item("BEV-005", "Ceylon Black Tea 200g", "Beverages", "pack", "520.00", "620.00", 30, 10),
				item("SNK-001", "Lemon Puff Biscuits 200g", "Snacks", "pack", "180.00", "220.00", 36, 12),
				item("SNK-002", "Cream Crackers 490g", "Snacks", "pack", "360.00", "430.00", 22, 10),
				item("SNK-003", "Potato Chips 100g", "Snacks", "pack", "210.00", "260.00", 9, 10),
				item("SNK-004", "Chocolate Bar 50g", "Snacks", "pcs", "140.00", "180.00", 60, 20),
				item("SNK-005", "Roasted Cashews 100g", "Snacks", "pack", "650.00", "780.00", 12, 5),
				item("HSH-001", "Sunlight Soap", "Household", "pcs", "98.00", "120.00", 80, 20),
				item("HSH-002", "Dishwash Liquid 500ml", "Household", "bottle", "340.00", "410.00", 25, 8),
				item("HSH-003", "Laundry Powder 1kg", "Household", "pack", "590.00", "690.00", 16, 6),
				item("HSH-004", "Toilet Paper 4 Rolls", "Household", "pack", "420.00", "495.00", 3, 8),
				item("HSH-005", "Mosquito Coils 10pcs", "Household", "pack", "160.00", "200.00", 40, 10),
				item("PSC-001", "Toothpaste 120g", "Personal Care", "pcs", "280.00", "340.00", 35, 10),
				item("PSC-002", "Shampoo 180ml", "Personal Care", "bottle", "520.00", "620.00", 11, 6),
				item("PSC-003", "Bath Soap 100g", "Personal Care", "pcs", "135.00", "165.00", 70, 20),
				item("PSC-004", "Hand Sanitizer 250ml", "Personal Care", "bottle", "450.00", "540.00", 2, 5),
				item("PSC-005", "Disposable Razors 5pcs", "Personal Care", "pack", "390.00", "470.00", 15, 5));

		for (Item item : itemRepository.saveAll(items)) {
			stockService.recordOpeningStock(item, admin);
		}
		log.info("Created {} demo items.", items.size());
	}

	private static Item item(String sku, String name, String category, String unit, String cost, String selling,
			int stock, int reorderLevel) {
		return Item.builder()
				.sku(sku)
				.name(name)
				.category(category)
				.unit(unit)
				.costPrice(new BigDecimal(cost))
				.sellingPrice(new BigDecimal(selling))
				.stockQuantity(stock)
				.reorderLevel(reorderLevel)
				.build();
	}
}
