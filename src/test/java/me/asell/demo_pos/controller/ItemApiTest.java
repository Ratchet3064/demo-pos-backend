package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Items and stock API (spec §4.3, §6.3) against the seeded demo data in H2.
 * Each test creates its own items with unique SKUs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ItemApiTest {

	@Autowired
	private MockMvc mockMvc;

	private String admin;
	private String cashier;

	@BeforeEach
	void logIn() throws Exception {
		admin = bearer("admin", "admin123");
		cashier = bearer("cashier", "cashier123");
	}

	// --- Create / update ---

	@Test
	void adminCreatesItemWithDerivedProfitAndOpeningStockMovement() throws Exception {
		long id = createItem("T-CREATE-1", "Test Rice 1kg", "120.00", "150.00", 25, 10);

		mockMvc.perform(withAuth(get("/api/items/" + id), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.sku").value("T-CREATE-1"))
				.andExpect(jsonPath("$.unit").value("pcs"))
				.andExpect(jsonPath("$.costPrice").value(120.00))
				.andExpect(jsonPath("$.unitProfit").value(30.00))
				.andExpect(jsonPath("$.marginPercent").value(20.00))
				.andExpect(jsonPath("$.lowStock").value(false))
				.andExpect(jsonPath("$.active").value(true));

		mockMvc.perform(withAuth(get("/api/items/" + id + "/stock-movements"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].type").value("RESTOCK"))
				.andExpect(jsonPath("$.content[0].changeQty").value(25))
				.andExpect(jsonPath("$.content[0].balanceAfter").value(25))
				.andExpect(jsonPath("$.content[0].reference").value("Opening stock"))
				.andExpect(jsonPath("$.content[0].performedBy").value("System Administrator"));
	}

	@Test
	void duplicateSkuIsRejectedCaseInsensitively() throws Exception {
		createItem("T-DUP-1", "Dup item", "10.00", "12.00", 1, 1);

		mockMvc.perform(withAuth(post("/api/items"), admin).contentType(MediaType.APPLICATION_JSON)
				.content(itemJson("t-dup-1", "Other", "10.00", "12.00", 1, 1)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("DUPLICATE"));
	}

	@Test
	void invalidItemIs400WithFieldErrors() throws Exception {
		mockMvc.perform(withAuth(post("/api/items"), admin).contentType(MediaType.APPLICATION_JSON)
				.content(itemJson("", "X", "-1.00", "0.00", -1, 5)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.sku").exists())
				.andExpect(jsonPath("$.fieldErrors.costPrice").exists())
				.andExpect(jsonPath("$.fieldErrors.sellingPrice").exists())
				.andExpect(jsonPath("$.fieldErrors.stockQuantity").exists());
	}

	@Test
	void updateChangesPricesButNotStock() throws Exception {
		long id = createItem("T-UPD-1", "Old name", "100.00", "120.00", 7, 3);

		mockMvc.perform(withAuth(put("/api/items/" + id), admin).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"sku":"T-UPD-1","name":"  New name  ","category":"  ","unit":"kg",
						 "costPrice":80.00,"sellingPrice":100.00,"reorderLevel":10,"stockQuantity":999}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("New name"))
				.andExpect(jsonPath("$.category").doesNotExist())
				.andExpect(jsonPath("$.unit").value("kg"))
				.andExpect(jsonPath("$.marginPercent").value(20.00))
				.andExpect(jsonPath("$.stockQuantity").value(7))
				.andExpect(jsonPath("$.lowStock").value(true));
	}

	// --- Role shaping ---

	@Test
	void cashierSeesNoCostFieldsAndOnlyActiveItems() throws Exception {
		long inactiveId = createItem("T-HIDDEN-1", "Hidden item", "10.00", "15.00", 5, 1);
		setActive(inactiveId, false);

		mockMvc.perform(withAuth(get("/api/items?size=100"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].sellingPrice").exists())
				.andExpect(jsonPath("$.content[*].costPrice").isEmpty())
				.andExpect(jsonPath("$.content[*].marginPercent").isEmpty())
				.andExpect(jsonPath("$.content[*].unitProfit").isEmpty())
				.andExpect(jsonPath("$.content[*].active", everyItem(org.hamcrest.Matchers.is(true))))
				.andExpect(jsonPath("$.content[*].sku", not(hasItem("T-HIDDEN-1"))));

		mockMvc.perform(withAuth(get("/api/items?active=false"), cashier))
				.andExpect(jsonPath("$.content[*].sku", not(hasItem("T-HIDDEN-1"))));
		mockMvc.perform(withAuth(get("/api/items/" + inactiveId), cashier))
				.andExpect(status().isNotFound());
	}

	@Test
	void cashierCannotChangeItemsOrSeeMovements() throws Exception {
		long id = createItem("T-CASHIER-1", "Item", "10.00", "15.00", 5, 1);

		mockMvc.perform(withAuth(post("/api/items"), cashier).contentType(MediaType.APPLICATION_JSON)
				.content(itemJson("T-CASHIER-2", "Item", "10.00", "15.00", 5, 1)))
				.andExpect(status().isForbidden());
		mockMvc.perform(withAuth(post("/api/items/" + id + "/stock-adjustments"), cashier)
				.contentType(MediaType.APPLICATION_JSON).content("{\"changeQty\":5,\"type\":\"RESTOCK\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(withAuth(get("/api/items/" + id + "/stock-movements"), cashier))
				.andExpect(status().isForbidden());
	}

	// --- Search & filters ---

	@Test
	void searchMatchesNameOrSkuAndFiltersByCategoryAndLowStock() throws Exception {
		mockMvc.perform(withAuth(get("/api/items?search=lemon puff"), admin))
				.andExpect(jsonPath("$.content[*].sku", hasItem("SNK-001")));
		mockMvc.perform(withAuth(get("/api/items?search=bev-00"), admin))
				.andExpect(jsonPath("$.content[*].sku", hasItems("BEV-001", "BEV-005")));
		mockMvc.perform(withAuth(get("/api/items?category=beverages&size=100"), admin))
				.andExpect(jsonPath("$.content[*].category", everyItem(org.hamcrest.Matchers.is("Beverages"))));

		String lowStock = mockMvc.perform(withAuth(get("/api/items?lowStock=true&size=100"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].sku", hasItems("GRC-004", "BEV-004", "HSH-004")))
				.andExpect(jsonPath("$.content[*].lowStock", everyItem(org.hamcrest.Matchers.is(true))))
				.andReturn().getResponse().getContentAsString();
		java.util.List<Integer> stock = JsonPath.read(lowStock, "$.content[*].stockQuantity");
		java.util.List<Integer> reorder = JsonPath.read(lowStock, "$.content[*].reorderLevel");
		for (int i = 0; i < stock.size(); i++) {
			org.hamcrest.MatcherAssert.assertThat(stock.get(i), lessThanOrEqualTo(reorder.get(i)));
		}
	}

	@Test
	void listIsPagedAndSortable() throws Exception {
		mockMvc.perform(withAuth(get("/api/items?size=5&page=1&sort=sku,asc"), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(5))
				.andExpect(jsonPath("$.content.length()").value(5));

		mockMvc.perform(withAuth(get("/api/items?sort=noSuchField"), admin))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
	}

	@Test
	void categoriesAreDistinctAndSorted() throws Exception {
		mockMvc.perform(withAuth(get("/api/items/categories"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0]").value("Beverages"))
				.andExpect(jsonPath("$", hasItems("Groceries", "Household", "Personal Care", "Snacks")));
	}

	@Test
	void skuLookupFindsOnlyActiveItems() throws Exception {
		long id = createItem("T-SKU-1", "Scan me", "10.00", "15.00", 5, 1);

		mockMvc.perform(withAuth(get("/api/items/sku/t-sku-1"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.costPrice").doesNotExist());

		setActive(id, false);
		mockMvc.perform(withAuth(get("/api/items/sku/T-SKU-1"), cashier))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("NOT_FOUND"));
	}

	// --- Stock adjustments ---

	@Test
	void restockAndDamageUpdateStockAndAreLogged() throws Exception {
		long id = createItem("T-STOCK-1", "Stock item", "10.00", "15.00", 5, 3);

		adjust(id, 10, "RESTOCK", "Delivery #42")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stockQuantity").value(15));
		adjust(id, -4, "DAMAGE", "Broken bottles")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stockQuantity").value(11));
		adjust(id, -1, "CORRECTION", null)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stockQuantity").value(10));

		mockMvc.perform(withAuth(get("/api/items/" + id + "/stock-movements"), admin))
				.andExpect(jsonPath("$.totalElements").value(4))
				.andExpect(jsonPath("$.content[0].type").value("CORRECTION"))
				.andExpect(jsonPath("$.content[0].balanceAfter").value(10))
				.andExpect(jsonPath("$.content[1].reference").value("Broken bottles"))
				.andExpect(jsonPath("$.content[1].changeQty").value(-4));
	}

	@Test
	void stockCannotGoBelowZero() throws Exception {
		long id = createItem("T-STOCK-2", "Scarce item", "10.00", "15.00", 3, 1);

		adjust(id, -5, "DAMAGE", null)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("INSUFFICIENT_STOCK"))
				.andExpect(jsonPath("$.message").value("Not enough stock for 'Scarce item'. Available: 3, requested: 5."));

		mockMvc.perform(withAuth(get("/api/items/" + id), admin))
				.andExpect(jsonPath("$.stockQuantity").value(3));
	}

	@Test
	void adjustmentRulesAreEnforced() throws Exception {
		long id = createItem("T-STOCK-3", "Rule item", "10.00", "15.00", 3, 1);

		adjust(id, -2, "RESTOCK", null).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_STOCK_ADJUSTMENT"));
		adjust(id, 2, "DAMAGE", null).andExpect(status().isBadRequest());
		adjust(id, 0, "CORRECTION", null).andExpect(status().isBadRequest());
		adjust(id, 2, "SALE", null).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_STOCK_ADJUSTMENT"));
		adjust(id, 2, "NOT_A_TYPE", null).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
	}

	// --- helpers ---

	private org.springframework.test.web.servlet.ResultActions adjust(long id, int qty, String type, String note)
			throws Exception {
		String noteJson = note == null ? "null" : "\"" + note + "\"";
		return mockMvc.perform(withAuth(post("/api/items/" + id + "/stock-adjustments"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"changeQty\":" + qty + ",\"type\":\"" + type + "\",\"note\":" + noteJson + "}"));
	}

	private void setActive(long id, boolean active) throws Exception {
		mockMvc.perform(withAuth(patch("/api/items/" + id + "/status"), admin).contentType(MediaType.APPLICATION_JSON)
				.content("{\"active\":" + active + "}"))
				.andExpect(status().isNoContent());
	}

	private long createItem(String sku, String name, String cost, String selling, int stock, int reorder)
			throws Exception {
		String body = mockMvc.perform(withAuth(post("/api/items"), admin).contentType(MediaType.APPLICATION_JSON)
				.content(itemJson(sku, name, cost, selling, stock, reorder)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	private static String itemJson(String sku, String name, String cost, String selling, int stock, int reorder) {
		return "{\"sku\":\"" + sku + "\",\"name\":\"" + name + "\",\"category\":\"Test\",\"costPrice\":" + cost
				+ ",\"sellingPrice\":" + selling + ",\"stockQuantity\":" + stock + ",\"reorderLevel\":" + reorder + "}";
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
