package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import me.asell.demo_pos.entity.Item;
import me.asell.demo_pos.entity.Order;
import me.asell.demo_pos.entity.OrderItem;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.DiscountType;
import me.asell.demo_pos.entity.enums.OrderStatus;
import me.asell.demo_pos.entity.enums.PaymentMethod;
import me.asell.demo_pos.repository.ItemRepository;
import me.asell.demo_pos.repository.OrderRepository;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.util.MoneyUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Dashboard and reports (spec §4.8, §4.9, acceptance scenarios 3, 6, 7, 8, 9). Report tests save
 * their orders directly on fixed dates in 2025, one month per test, so other tests' sales of
 * today never change the figures.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportApiTest {

	private static final AtomicInteger SEQ = new AtomicInteger();

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ItemRepository itemRepository;
	@Autowired
	private OrderRepository orderRepository;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private TransactionTemplate transactionTemplate;

	private String admin;
	private String cashier;

	@BeforeEach
	void logIn() throws Exception {
		admin = bearer("admin", "admin123");
		cashier = bearer("cashier", "cashier123");
	}

	@Test
	void profitAndMarginOfScenario3AndVoidedOrdersAreLeftOut() throws Exception {
		Item item = item("80.00", "120.00", 50, 5);
		saveOrder(at("2025-03-05T10:00"), "10%", OrderStatus.COMPLETED, item, 10);
		saveOrder(at("2025-03-05T11:00"), null, OrderStatus.VOIDED, item, 5);

		mockMvc.perform(withAuth(get("/api/reports/revenue?period=DAILY&from=2025-03-04&to=2025-03-06"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.period").value("DAILY"))
				.andExpect(jsonPath("$.summary.orders").value(1))
				.andExpect(jsonPath("$.summary.grossSales").value(1200.00))
				.andExpect(jsonPath("$.summary.discounts").value(120.00))
				.andExpect(jsonPath("$.summary.netRevenue").value(1080.00))
				.andExpect(jsonPath("$.summary.cogs").value(800.00))
				.andExpect(jsonPath("$.summary.profit").value(280.00))
				.andExpect(jsonPath("$.summary.marginPercent").value(25.93))
				.andExpect(jsonPath("$.summary.avgOrderValue").value(1080.00))
				.andExpect(jsonPath("$.summary.itemsSold").value(10))
				// empty days are listed with zeros
				.andExpect(jsonPath("$.buckets.length()").value(3))
				.andExpect(jsonPath("$.buckets[0].label").value("04 Mar 2025"))
				.andExpect(jsonPath("$.buckets[0].orders").value(0))
				.andExpect(jsonPath("$.buckets[0].netRevenue").value(0.00))
				.andExpect(jsonPath("$.buckets[0].marginPercent").isEmpty())
				.andExpect(jsonPath("$.buckets[1].netRevenue").value(1080.00))
				.andExpect(jsonPath("$.topItems.length()").value(1))
				.andExpect(jsonPath("$.topItems[0].quantitySold").value(10))
				.andExpect(jsonPath("$.topItems[0].revenue").value(1080.00))
				.andExpect(jsonPath("$.topItems[0].profit").value(280.00))
				.andExpect(jsonPath("$.topItems[0].marginPercent").value(25.93));
	}

	@Test
	void weeklyBucketsAreCutToTheRangeAndSundayNightCountsInItsWeekOfScenario8() throws Exception {
		Item item = item("50.00", "100.00", 50, 5);
		saveOrder(at("2025-04-13T23:30"), null, OrderStatus.COMPLETED, item, 1); // Sunday
		saveOrder(at("2025-04-14T00:10"), null, OrderStatus.COMPLETED, item, 2); // Monday

		mockMvc.perform(withAuth(get("/api/reports/revenue?period=WEEKLY&from=2025-04-09&to=2025-04-15"), admin))
				.andExpect(jsonPath("$.buckets.length()").value(2))
				.andExpect(jsonPath("$.buckets[0].label").value("09 Apr – 13 Apr 2025"))
				.andExpect(jsonPath("$.buckets[0].start").value("2025-04-09"))
				.andExpect(jsonPath("$.buckets[0].netRevenue").value(100.00))
				.andExpect(jsonPath("$.buckets[1].label").value("14 Apr – 15 Apr 2025"))
				.andExpect(jsonPath("$.buckets[1].netRevenue").value(200.00))
				.andExpect(jsonPath("$.summary.netRevenue").value(300.00));

		mockMvc.perform(withAuth(get("/api/reports/revenue?period=MONTHLY&from=2025-03-20&to=2025-04-30"), admin))
				.andExpect(jsonPath("$.buckets.length()").value(2))
				.andExpect(jsonPath("$.buckets[1].label").value("Apr 2025"))
				.andExpect(jsonPath("$.buckets[1].netRevenue").value(300.00));
	}

	@Test
	void topItemsShareTheOrderDiscountAcrossLines() throws Exception {
		Item cheap = item("50.00", "100.00", 50, 5);
		Item dear = item("100.00", "200.00", 50, 5);
		// subtotal 300.00, fixed discount 100.00 → shares 33.33 and 66.67
		saveOrder(at("2025-05-10T12:00"), "100.00", OrderStatus.COMPLETED, cheap, 1, dear, 1);

		mockMvc.perform(withAuth(get("/api/reports/revenue?period=DAILY&from=2025-05-10&to=2025-05-10"), admin))
				.andExpect(jsonPath("$.summary.netRevenue").value(200.00))
				.andExpect(jsonPath("$.topItems.length()").value(2))
				.andExpect(jsonPath("$.topItems[0].itemId").value(dear.getId()))
				.andExpect(jsonPath("$.topItems[0].revenue").value(133.33))
				.andExpect(jsonPath("$.topItems[0].profit").value(33.33))
				.andExpect(jsonPath("$.topItems[1].revenue").value(66.67))
				.andExpect(jsonPath("$.topItems[1].profit").value(16.67));
	}

	@Test
	void revenueCsvHasEveryBucketAndATotalsRow() throws Exception {
		Item item = item("10.00", "25.00", 50, 5);
		saveOrder(at("2025-06-02T09:00"), null, OrderStatus.COMPLETED, item, 4);

		String csv = mockMvc.perform(withAuth(get("/api/reports/revenue/export?period=DAILY&from=2025-06-01&to=2025-06-02"), admin))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/csv"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						containsString("filename=\"revenue-daily-2025-06-01-to-2025-06-02.csv\"")))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

		org.assertj.core.api.Assertions.assertThat(csv.split("\r\n")).containsExactly(
				"﻿Period,From,To,Orders,Gross sales,Discounts,Net revenue,COGS,Profit,Margin %,Avg. order value,Items sold",
				"01 Jun 2025,2025-06-01,2025-06-01,0,0.00,0.00,0.00,0.00,0.00,,0.00,0",
				"02 Jun 2025,2025-06-02,2025-06-02,1,100.00,0.00,100.00,40.00,60.00,60.00,100.00,4",
				"Total,2025-06-01,2025-06-02,1,100.00,0.00,100.00,40.00,60.00,60.00,100.00,4");
	}

	@Test
	void badRangesAreRejected() throws Exception {
		mockMvc.perform(withAuth(get("/api/reports/revenue?from=2025-02-10&to=2025-02-01"), admin))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
		mockMvc.perform(withAuth(get("/api/reports/revenue?period=DAILY&from=2020-01-01&to=2025-01-01"), admin))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("too long")));
		mockMvc.perform(withAuth(get("/api/reports/revenue?period=YEARLY"), admin))
				.andExpect(status().isBadRequest());
		// defaults: last 30 days
		mockMvc.perform(withAuth(get("/api/reports/revenue"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.buckets.length()").value(30));
	}

	@Test
	void cashiersCannotOpenReportsOfScenario9() throws Exception {
		for (String url : new String[] { "/api/reports/revenue", "/api/reports/revenue/export",
				"/api/reports/low-stock", "/api/reports/low-stock/export" }) {
			mockMvc.perform(withAuth(get(url), cashier)).andExpect(status().isForbidden());
		}
	}

	@Test
	void dashboardHidesProfitFromCashiers() throws Exception {
		mockMvc.perform(withAuth(get("/api/reports/dashboard"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.todayRevenue").exists())
				.andExpect(jsonPath("$.todayOrders").exists())
				.andExpect(jsonPath("$.todayProfit").exists())
				.andExpect(jsonPath("$.lowStockCount").exists())
				.andExpect(jsonPath("$.last7Days.length()").value(7));

		String before = mockMvc.perform(withAuth(get("/api/reports/dashboard"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.todayProfit").doesNotExist())
				.andExpect(jsonPath("$.todayMarginPercent").doesNotExist())
				.andExpect(jsonPath("$.last7Days").doesNotExist())
				.andReturn().getResponse().getContentAsString();

		// A sale shows up in today's figures right away.
		Item item = item("10.00", "40.00", 20, 5);
		mockMvc.perform(withAuth(post("/api/orders"), cashier).contentType(MediaType.APPLICATION_JSON)
				.content("{\"items\":[{\"itemId\":" + item.getId() + ",\"quantity\":1}],\"paymentMethod\":\"CARD\"}"))
				.andExpect(status().isCreated());
		String after = mockMvc.perform(withAuth(get("/api/reports/dashboard"), cashier))
				.andReturn().getResponse().getContentAsString();
		org.assertj.core.api.Assertions.assertThat(((Number) JsonPath.read(after, "$.todayOrders")).intValue())
				.isEqualTo(((Number) JsonPath.read(before, "$.todayOrders")).intValue() + 1);
	}

	@Test
	void lowStockListsActiveItemsAtOrBelowTheirReorderLevelOfScenario6() throws Exception {
		String category = "LowTest" + SEQ.incrementAndGet();
		Item out = item("10.00", "20.00", 0, 5, category);
		Item low = item("10.00", "20.00", 3, 5, category);
		Item atLevel = item("10.00", "20.00", 5, 5, category);
		item("10.00", "20.00", 10, 5, category); // fine
		Item inactive = item("10.00", "20.00", 0, 5, category);
		mockMvc.perform(withAuth(patch("/api/items/" + inactive.getId() + "/status"), admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"));

		long countBefore = lowStockCount();
		mockMvc.perform(withAuth(get("/api/reports/low-stock?category=" + category.toLowerCase()), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].id").value(out.getId()))
				.andExpect(jsonPath("$[0].status").value("OUT_OF_STOCK"))
				.andExpect(jsonPath("$[0].shortfall").value(5))
				.andExpect(jsonPath("$[0].costPrice").value(10.00))
				.andExpect(jsonPath("$[1].id").value(low.getId()))
				.andExpect(jsonPath("$[1].status").value("LOW"))
				.andExpect(jsonPath("$[1].shortfall").value(2))
				.andExpect(jsonPath("$[2].id").value(atLevel.getId()))
				.andExpect(jsonPath("$[2].shortfall").value(0));

		// Selling an item down to its reorder level adds it to the list and the dashboard count.
		Item selling = item("10.00", "20.00", 7, 5, category);
		mockMvc.perform(withAuth(post("/api/orders"), cashier).contentType(MediaType.APPLICATION_JSON)
				.content("{\"items\":[{\"itemId\":" + selling.getId() + ",\"quantity\":2}],\"paymentMethod\":\"CARD\"}"))
				.andExpect(status().isCreated());
		org.assertj.core.api.Assertions.assertThat(lowStockCount()).isEqualTo(countBefore + 1);

		mockMvc.perform(withAuth(get("/api/reports/low-stock/export?category=" + category), admin))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment")))
				.andExpect(content().string(containsString("Out of stock")));
	}

	// --- helpers ---

	private long lowStockCount() throws Exception {
		return ((Number) JsonPath.read(mockMvc.perform(withAuth(get("/api/reports/dashboard"), admin))
				.andReturn().getResponse().getContentAsString(), "$.lowStockCount")).longValue();
	}

	private static LocalDateTime at(String isoDateTime) {
		return LocalDateTime.parse(isoDateTime);
	}

	private Item item(String cost, String selling, int stock, int reorderLevel) {
		return item(cost, selling, stock, reorderLevel, "Report tests");
	}

	private Item item(String cost, String selling, int stock, int reorderLevel, String category) {
		int n = SEQ.incrementAndGet();
		return itemRepository.save(Item.builder()
				.sku("T-RPT-" + n)
				.name("Report item " + n)
				.category(category)
				.unit("pcs")
				.costPrice(new BigDecimal(cost))
				.sellingPrice(new BigDecimal(selling))
				.stockQuantity(stock)
				.reorderLevel(reorderLevel)
				.build());
	}

	/**
	 * Saves a historic order like checkout would (stock untouched). {@code discount} is null, a
	 * percentage such as "10%" or a fixed amount. {@code lines} alternates item and quantity.
	 */
	private void saveOrder(LocalDateTime at, String discount, OrderStatus status, Object... lines) {
		transactionTemplate.executeWithoutResult(tx -> {
			User cashierUser = userRepository.findByUsernameIgnoreCase("cashier").orElseThrow();
			Order order = Order.builder().status(status).build();
			BigDecimal subtotal = MoneyUtils.ZERO;
			BigDecimal cost = MoneyUtils.ZERO;
			for (int i = 0; i < lines.length; i += 2) {
				Item item = (Item) lines[i];
				int qty = (Integer) lines[i + 1];
				OrderItem line = OrderItem.builder().item(itemRepository.getReferenceById(item.getId()))
						.itemName(item.getName()).sku(item.getSku())
						.unitPrice(item.getSellingPrice()).unitCost(item.getCostPrice()).quantity(qty)
						.lineTotal(MoneyUtils.multiply(item.getSellingPrice(), qty))
						.lineCost(MoneyUtils.multiply(item.getCostPrice(), qty))
						.build();
				order.addLine(line);
				subtotal = subtotal.add(line.getLineTotal());
				cost = cost.add(line.getLineCost());
			}
			DiscountType type = DiscountType.NONE;
			BigDecimal value = MoneyUtils.ZERO;
			BigDecimal amount = MoneyUtils.ZERO;
			if (discount != null && discount.endsWith("%")) {
				type = DiscountType.PERCENTAGE;
				value = MoneyUtils.round(new BigDecimal(discount.substring(0, discount.length() - 1)));
				amount = MoneyUtils.percentOf(subtotal, value);
			} else if (discount != null) {
				type = DiscountType.FIXED;
				value = amount = MoneyUtils.round(new BigDecimal(discount));
			}
			BigDecimal total = subtotal.subtract(amount);
			order.setOrderNumber("T-RPT-O" + SEQ.incrementAndGet());
			order.setOrderDate(at);
			order.setCashier(cashierUser);
			order.setSubtotal(subtotal);
			order.setDiscountType(type);
			order.setDiscountValue(value);
			order.setDiscountAmount(amount);
			order.setTotal(total);
			order.setTotalCost(cost);
			order.setProfit(total.subtract(cost));
			order.setPaymentMethod(PaymentMethod.CARD);
			if (status == OrderStatus.VOIDED) {
				order.setVoidedBy(cashierUser);
				order.setVoidedAt(at.plusMinutes(5));
				order.setVoidReason("Test");
			}
			orderRepository.save(order);
		});
	}

	private static MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder request, String bearer) {
		return request.header(HttpHeaders.AUTHORIZATION, bearer);
	}

	private String bearer(String username, String password) throws Exception {
		String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(response, "$.token");
	}
}
