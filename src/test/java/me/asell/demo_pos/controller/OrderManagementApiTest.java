package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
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
 * Order history and void (spec Â§4.5.6, Â§6.5 and acceptance scenario 7).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderManagementApiTest {

	private static final AtomicInteger SEQ = new AtomicInteger();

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
	void voidRestoresStockAndCanOnlyHappenOnce() throws Exception {
		long item = createItem("Void item", "60.00", "100.00", 10);
		long orderId = idOf(cardSale(cashier, item, 3, null));
		String orderNumber = orderNumberOf(orderId);
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(7));

		voidOrder(orderId, admin, "{\"reason\":\"  Wrong items rung up  \"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("VOIDED"))
				.andExpect(jsonPath("$.voidReason").value("Wrong items rung up"))
				.andExpect(jsonPath("$.voidedByName").value("System Administrator"))
				.andExpect(jsonPath("$.voidedAt").exists());

		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(10));
		mockMvc.perform(withAuth(get("/api/items/" + item + "/stock-movements"), admin))
				.andExpect(jsonPath("$.content[0].type").value("VOID_RETURN"))
				.andExpect(jsonPath("$.content[0].changeQty").value(3))
				.andExpect(jsonPath("$.content[0].reference").value(orderNumber))
				.andExpect(jsonPath("$.content[0].performedBy").value("System Administrator"));

		voidOrder(orderId, admin, "{\"reason\":\"Again\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("INVALID_STATE"));
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(10));

		mockMvc.perform(withAuth(get("/api/orders/" + orderId), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("VOIDED"));
	}

	@Test
	void voidNeedsAnAdminAndAReason() throws Exception {
		long item = createItem("Guarded item", "10.00", "20.00", 5);
		long orderId = idOf(cardSale(cashier, item, 1, null));

		voidOrder(orderId, cashier, "{\"reason\":\"Cashier attempt\"}")
				.andExpect(status().isForbidden());
		voidOrder(orderId, admin, "{\"reason\":\"   \"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.reason").exists());
		voidOrder(orderId, admin, "{\"reason\":\"" + "x".repeat(256) + "\"}")
				.andExpect(status().isBadRequest());
		voidOrder(999999, admin, "{\"reason\":\"Missing\"}")
				.andExpect(status().isNotFound());

		mockMvc.perform(withAuth(get("/api/orders/" + orderId), admin))
				.andExpect(jsonPath("$.status").value("COMPLETED"));
		stockOf(item).andExpect(jsonPath("$.stockQuantity").value(4));
	}

	@Test
	void voidedOrdersLeaveTheCustomerTotalsButStayInTheirHistory() throws Exception {
		long customerId = createCustomer("History Customer");
		long item = createItem("History item", "50.00", "100.00", 10);
		long kept = idOf(cardSale(cashier, item, 2, customerId));
		long voided = idOf(cardSale(cashier, item, 1, customerId));
		voidOrder(voided, admin, "{\"reason\":\"Customer changed mind\"}").andExpect(status().isOk());

		mockMvc.perform(withAuth(get("/api/customers/" + customerId), cashier))
				.andExpect(jsonPath("$.orderCount").value(1))
				.andExpect(jsonPath("$.totalSpent").value(200.00));

		mockMvc.perform(withAuth(get("/api/customers/" + customerId + "/orders"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				// newest first
				.andExpect(jsonPath("$.content[0].id").value(voided))
				.andExpect(jsonPath("$.content[0].status").value("VOIDED"))
				.andExpect(jsonPath("$.content[1].id").value(kept))
				.andExpect(jsonPath("$.content[1].total").value(200.00))
				.andExpect(jsonPath("$.content[1].customerName").value("History Customer"))
				.andExpect(jsonPath("$.content[1].cashierName").value("Demo Cashier"))
				.andExpect(jsonPath("$.content[1].profit").doesNotExist());

		mockMvc.perform(withAuth(get("/api/customers/" + customerId + "/orders"), admin))
				.andExpect(jsonPath("$.content[1].profit").value(100.00));
		mockMvc.perform(withAuth(get("/api/customers/999999/orders"), admin))
				.andExpect(status().isNotFound());
	}

	@Test
	void adminListFiltersCombine() throws Exception {
		long customerId = createCustomer("Filter Customer");
		long item = createItem("Filter item", "10.00", "40.00", 20);
		long card = idOf(cardSale(admin, item, 1, customerId));
		long cash = idOf(checkout(admin, """
				{"customerId":%d,"items":[{"itemId":%d,"quantity":2}],"paymentMethod":"CASH","amountTendered":100}
				""".formatted(customerId, item)));
		long voided = idOf(cardSale(admin, item, 1, customerId));
		voidOrder(voided, admin, "{\"reason\":\"Test\"}").andExpect(status().isOk());
		String today = LocalDate.now(ZoneId.of("Asia/Colombo")).toString();

		list(admin, "customerId=" + customerId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.content[0].id").value(voided))
				.andExpect(jsonPath("$.content[2].id").value(card));
		list(admin, "customerId=" + customerId + "&paymentMethod=CASH")
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(cash))
				.andExpect(jsonPath("$.content[0].total").value(80.00))
				.andExpect(jsonPath("$.content[0].profit").value(60.00));
		list(admin, "customerId=" + customerId + "&status=VOIDED")
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(voided));
		list(admin, "customerId=" + customerId + "&from=" + today + "&to=" + today)
				.andExpect(jsonPath("$.totalElements").value(3));
		list(admin, "customerId=" + customerId + "&to=2020-01-01")
				.andExpect(jsonPath("$.totalElements").value(0));

		String orderNumber = orderNumberOf(cash);
		list(admin, "orderNumber=" + orderNumber.substring(4).toLowerCase())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].orderNumber").value(orderNumber));

		list(admin, "from=2026-02-10&to=2026-02-01")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
		list(admin, "status=NOPE")
				.andExpect(status().isBadRequest());
	}

	@Test
	void cashiersOnlyListTheirOwnOrdersFromToday() throws Exception {
		long item = createItem("Own item", "10.00", "30.00", 20);
		long mine = idOf(cardSale(cashier, item, 1, null));
		long adminSale = idOf(cardSale(admin, item, 1, null));
		long cashierId = userIdOf(cashier);

		// The cashier's own filters cannot widen the view: another cashier or an old date range.
		list(cashier, "cashierId=1&from=2020-01-01&to=2020-01-31&size=100")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id", hasItem((int) mine)))
				.andExpect(jsonPath("$.content[*].id", not(hasItem((int) adminSale))))
				.andExpect(jsonPath("$.content[*].cashierName", everyItem(is("Demo Cashier"))))
				.andExpect(jsonPath("$.content[0].profit").doesNotExist());

		list(admin, "cashierId=" + cashierId + "&size=100")
				.andExpect(jsonPath("$.content[*].id", hasItem((int) mine)))
				.andExpect(jsonPath("$.content[*].id", not(hasItem((int) adminSale))));
	}

	// --- helpers ---

	private ResultActions list(String bearer, String query) throws Exception {
		return mockMvc.perform(withAuth(get("/api/orders?" + query), bearer));
	}

	private ResultActions voidOrder(long orderId, String bearer, String body) throws Exception {
		return mockMvc.perform(withAuth(post("/api/orders/" + orderId + "/void"), bearer)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions cardSale(String bearer, long itemId, int quantity, Long customerId) throws Exception {
		String customer = customerId == null ? "" : "\"customerId\":" + customerId + ",";
		return checkout(bearer, "{" + customer + "\"items\":[{\"itemId\":" + itemId + ",\"quantity\":" + quantity
				+ "}],\"paymentMethod\":\"CARD\"}")
				.andExpect(status().isCreated());
	}

	private ResultActions checkout(String bearer, String body) throws Exception {
		return mockMvc.perform(withAuth(post("/api/orders"), bearer)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String orderNumberOf(long orderId) throws Exception {
		return JsonPath.read(mockMvc.perform(withAuth(get("/api/orders/" + orderId), admin))
				.andReturn().getResponse().getContentAsString(), "$.orderNumber");
	}

	private long userIdOf(String bearer) throws Exception {
		return ((Number) JsonPath.read(mockMvc.perform(withAuth(get("/api/auth/me"), bearer))
				.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
	}

	private ResultActions stockOf(long itemId) throws Exception {
		return mockMvc.perform(withAuth(get("/api/items/" + itemId), admin));
	}

	private long createItem(String name, String cost, String selling, int stock) throws Exception {
		String sku = "T-OM-" + SEQ.incrementAndGet();
		return idOf(mockMvc.perform(withAuth(post("/api/items"), admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"sku\":\"" + sku + "\",\"name\":\"" + name + "\",\"costPrice\":" + cost
						+ ",\"sellingPrice\":" + selling + ",\"stockQuantity\":" + stock + ",\"reorderLevel\":1}"))
				.andExpect(status().isCreated()));
	}

	private long createCustomer(String name) throws Exception {
		String phone = "07788" + String.format("%05d", SEQ.incrementAndGet());
		return idOf(mockMvc.perform(withAuth(post("/api/customers"), admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"phone\":\"" + phone + "\"}"))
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
