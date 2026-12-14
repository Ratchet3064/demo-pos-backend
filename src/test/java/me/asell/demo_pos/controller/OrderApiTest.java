package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Checkout (spec §4.5, §6.5 and acceptance scenarios 1, 2, 3, 5). Each test creates its own
 * items so stock assertions do not depend on other tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiTest {

	private static final AtomicInteger SKU = new AtomicInteger();

	@Autowired
	private MockMvc mockMvc;

	private String admin;
	private String cashier;

	@BeforeEach
	void logIn() throws Exception {
		admin = bearer("admin", "admin123");
		cashier = bearer("cashier", "cashier123");
	}

	@Test
	void percentageDiscountAndCashChangeOfScenario1() throws Exception {
		long milk = createItem("Milk 400g", "1020.00", "1150.00", 10);
		long soap = createItem("Soap", "98.00", "120.00", 10);

		String body = checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":2},{"itemId":%d,"quantity":3}],
				 "discountType":"PERCENTAGE","discountValue":10,"discountNote":"Loyal customer",
				 "paymentMethod":"CASH","amountTendered":2500.00}
				""".formatted(milk, soap))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.orderNumber", matchesPattern("INV-\\d{8}-\\d{4}")))
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.cashierName").value("Demo Cashier"))
				.andExpect(jsonPath("$.customer").doesNotExist())
				.andExpect(jsonPath("$.lines.length()").value(2))
				.andExpect(jsonPath("$.lines[0].itemName").value("Milk 400g"))
				.andExpect(jsonPath("$.lines[0].unitPrice").value(1150.00))
				.andExpect(jsonPath("$.lines[0].lineTotal").value(2300.00))
				.andExpect(jsonPath("$.lines[1].lineTotal").value(360.00))
				.andExpect(jsonPath("$.itemCount").value(5))
				.andExpect(jsonPath("$.subtotal").value(2660.00))
				.andExpect(jsonPath("$.discountAmount").value(266.00))
				.andExpect(jsonPath("$.discountNote").value("Loyal customer"))
				.andExpect(jsonPath("$.total").value(2394.00))
				.andExpect(jsonPath("$.amountTendered").value(2500.00))
				.andExpect(jsonPath("$.changeAmount").value(106.00))
				// cashier: no cost data
				.andExpect(jsonPath("$.totalCost").doesNotExist())
				.andExpect(jsonPath("$.profit").doesNotExist())
				.andExpect(jsonPath("$.marginPercent").doesNotExist())
				.andExpect(jsonPath("$.lines[0].unitCost").doesNotExist())
				.andReturn().getResponse().getContentAsString();

		String orderNumber = JsonPath.read(body, "$.orderNumber");
		stockOf(milk).andExpect(jsonPath("$.stockQuantity").value(8));
		stockOf(soap).andExpect(jsonPath("$.stockQuantity").value(7));
		mockMvc.perform(withAuth(get("/api/items/" + milk + "/stock-movements"), admin))
				.andExpect(jsonPath("$.content[0].type").value("SALE"))
				.andExpect(jsonPath("$.content[0].changeQty").value(-2))
				.andExpect(jsonPath("$.content[0].reference").value(orderNumber))
				.andExpect(jsonPath("$.content[0].performedBy").value("Demo Cashier"));
	}

	@Test
	void profitAndMarginForAdminOfScenario3() throws Exception {
		long item = createItem("Profit item", "80.00", "120.00", 20);
		long id = idOf(checkout(admin, """
				{"items":[{"itemId":%d,"quantity":10}],"discountType":"PERCENTAGE","discountValue":10,
				 "paymentMethod":"CARD","cardReference":" 1234 "}
				""".formatted(item))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.total").value(1080.00))
				.andExpect(jsonPath("$.totalCost").value(800.00))
				.andExpect(jsonPath("$.profit").value(280.00))
				.andExpect(jsonPath("$.marginPercent").value(25.93))
				.andExpect(jsonPath("$.paymentMethod").value("CARD"))
				.andExpect(jsonPath("$.cardReference").value("1234"))
				.andExpect(jsonPath("$.changeAmount").doesNotExist())
				.andExpect(jsonPath("$.amountTendered").doesNotExist()));

		mockMvc.perform(withAuth(get("/api/orders/" + id), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.profit").value(280.00));
	}

	@Test
	void fixedDiscountOfScenario2() throws Exception {
		long item = createItem("Fixed item", "500.00", "1000.00", 10);
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":1}],"discountType":"FIXED","discountValue":150.00,
				 "paymentMethod":"CASH","amountTendered":850.00}
				""".formatted(item))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.discountAmount").value(150.00))
				.andExpect(jsonPath("$.total").value(850.00))
				.andExpect(jsonPath("$.changeAmount").value(0.00));

		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":1}],"discountType":"FIXED","discountValue":1200.00,
				 "paymentMethod":"CASH","amountTendered":5000.00}
				""".formatted(item))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_DISCOUNT"));
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(9));
	}

	@Test
	void insufficientStockRejectsTheWholeOrderOfScenario5() throws Exception {
		long plenty = createItem("Plenty", "10.00", "20.00", 50);
		long scarce = createItem("Scarce", "10.00", "20.00", 2);

		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":5},{"itemId":%d,"quantity":3}],
				 "paymentMethod":"CASH","amountTendered":1000}
				""".formatted(plenty, scarce))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("INSUFFICIENT_STOCK"))
				.andExpect(jsonPath("$.message").value("Not enough stock for 'Scarce'. Available: 2, requested: 3."));

		stockOf(plenty).andExpect(jsonPath("$.stockQuantity").value(50));
		stockOf(scarce).andExpect(jsonPath("$.stockQuantity").value(2));
		mockMvc.perform(withAuth(get("/api/items/" + plenty + "/stock-movements"), admin))
				.andExpect(jsonPath("$.totalElements").value(1)); // opening stock only
	}

	@Test
	void repeatedItemsAreMergedBeforeTheStockCheck() throws Exception {
		long item = createItem("Merge", "10.00", "20.00", 3);
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":2},{"itemId":%d,"quantity":2}],
				 "paymentMethod":"CASH","amountTendered":1000}
				""".formatted(item, item))
				.andExpect(status().isConflict());
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":2},{"itemId":%d,"quantity":1}],
				 "paymentMethod":"CASH","amountTendered":1000}
				""".formatted(item, item))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.lines.length()").value(1))
				.andExpect(jsonPath("$.lines[0].quantity").value(3));
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(0));
	}

	@Test
	void cashPaymentMustCoverTheTotal() throws Exception {
		long item = createItem("Cash item", "10.00", "100.00", 5);
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":1}],"paymentMethod":"CASH","amountTendered":99.99}
				""".formatted(item))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INSUFFICIENT_PAYMENT"));
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":1}],"paymentMethod":"CASH"}
				""".formatted(item))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INSUFFICIENT_PAYMENT"));
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(5));
	}

	@Test
	void invalidRequestsAreRejected() throws Exception {
		checkout(cashier, "{\"items\":[],\"paymentMethod\":\"CASH\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.items").exists());

		long item = createItem("Valid item", "10.00", "20.00", 5);
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":0}],"paymentMethod":"CASH","amountTendered":100}
				""".formatted(item))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
		checkout(cashier, """
				{"items":[{"itemId":999999,"quantity":1}],"paymentMethod":"CASH","amountTendered":100}
				""")
				.andExpect(status().isNotFound());

		mockMvc.perform(withAuth(patch("/api/items/" + item + "/status"), admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"));
		checkout(cashier, """
				{"items":[{"itemId":%d,"quantity":1}],"paymentMethod":"CASH","amountTendered":100}
				""".formatted(item))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("OPERATION_NOT_ALLOWED"));
	}

	@Test
	void customerIsAttachedAndTheirTotalsUpdate() throws Exception {
		long customerId = ((Number) JsonPath.read(mockMvc.perform(withAuth(post("/api/customers"), cashier)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Order Customer\",\"phone\":\"0779990001\"}"))
				.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
		long item = createItem("Customer item", "10.00", "250.00", 10);

		checkout(cashier, """
				{"customerId":%d,"items":[{"itemId":%d,"quantity":2}],"paymentMethod":"CARD"}
				""".formatted(customerId, item))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.customer.name").value("Order Customer"))
				.andExpect(jsonPath("$.customer.phone").value("0779990001"));

		mockMvc.perform(withAuth(get("/api/customers/" + customerId), cashier))
				.andExpect(jsonPath("$.orderCount").value(1))
				.andExpect(jsonPath("$.totalSpent").value(500.00));
	}

	@Test
	void orderNumbersCountUpAndCashiersOnlySeeTheirOwnOrders() throws Exception {
		long item = createItem("Number item", "10.00", "20.00", 10);
		String first = JsonPath.read(checkout(admin, cardOrder(item)).andReturn().getResponse().getContentAsString(),
				"$.orderNumber");
		long secondId = idOf(checkout(admin, cardOrder(item)));
		String second = JsonPath.read(mockMvc.perform(withAuth(get("/api/orders/" + secondId), admin))
				.andReturn().getResponse().getContentAsString(), "$.orderNumber");

		int firstSeq = Integer.parseInt(first.substring(first.lastIndexOf('-') + 1));
		int secondSeq = Integer.parseInt(second.substring(second.lastIndexOf('-') + 1));
		org.assertj.core.api.Assertions.assertThat(secondSeq).isEqualTo(firstSeq + 1);
		org.assertj.core.api.Assertions.assertThat(second.substring(0, 12)).isEqualTo(first.substring(0, 12));

		mockMvc.perform(withAuth(get("/api/orders/" + secondId), cashier))
				.andExpect(status().isNotFound());
	}

	@Test
	void shopSettingsAreReadableByAnyUser() throws Exception {
		mockMvc.perform(withAuth(get("/api/settings/shop"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Demo Retail Shop"))
				.andExpect(jsonPath("$.receiptFooter").value("Thank you! Come again."));
	}

	// --- helpers ---

	private static String cardOrder(long itemId) {
		return "{\"items\":[{\"itemId\":" + itemId + ",\"quantity\":1}],\"paymentMethod\":\"CARD\"}";
	}

	private ResultActions checkout(String bearer, String body) throws Exception {
		return mockMvc.perform(withAuth(post("/api/orders"), bearer)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions stockOf(long itemId) throws Exception {
		return mockMvc.perform(withAuth(get("/api/items/" + itemId), admin));
	}

	private long createItem(String name, String cost, String selling, int stock) throws Exception {
		String sku = "T-ORD-" + SKU.incrementAndGet();
		return idOf(mockMvc.perform(withAuth(post("/api/items"), admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"sku\":\"" + sku + "\",\"name\":\"" + name + "\",\"costPrice\":" + cost
						+ ",\"sellingPrice\":" + selling + ",\"stockQuantity\":" + stock + ",\"reorderLevel\":1}"))
				.andExpect(status().isCreated()));
	}

	private static long idOf(ResultActions result) throws Exception {
		return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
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
