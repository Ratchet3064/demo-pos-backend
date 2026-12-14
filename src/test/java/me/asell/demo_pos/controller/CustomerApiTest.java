package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Customer API (spec §4.4, §6.4) against the seeded demo data in H2.
 * Each test creates its own customers with unique phone numbers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerApiTest {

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
	void cashierCreatesCustomerWithNormalisedFields() throws Exception {
		long id = idOf(create(cashier, """
				{"name":"  Test Person  ","phone":" 0770000001 ","email":"  ","address":" 1 Main St "}
				""").andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Test Person"))
				.andExpect(jsonPath("$.phone").value("0770000001"))
				.andExpect(jsonPath("$.email").doesNotExist())
				.andExpect(jsonPath("$.address").value("1 Main St"))
				.andExpect(jsonPath("$.active").value(true)));

		mockMvc.perform(withAuth(get("/api/customers/" + id), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.orderCount").value(0))
				.andExpect(jsonPath("$.totalSpent").value(0.00));
	}

	@Test
	void quickAddNeedsOnlyNameAndPhone() throws Exception {
		create(cashier, "{\"name\":\"Quick Add\",\"phone\":\"0770000002\"}")
				.andExpect(status().isCreated());
	}

	@Test
	void invalidCustomerIs400WithFieldErrors() throws Exception {
		create(admin, "{\"name\":\"\",\"phone\":\"771234567\",\"email\":\"not-an-email\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.name").exists())
				.andExpect(jsonPath("$.fieldErrors.phone").value("must be 10 digits starting with 0"))
				.andExpect(jsonPath("$.fieldErrors.email").exists());

		create(admin, "{\"name\":\"X\",\"phone\":\"07712345678\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.phone").exists());
	}

	@Test
	void duplicatePhoneIsRejectedOnCreateAndUpdate() throws Exception {
		create(admin, json("Dup One", "0770000003")).andExpect(status().isCreated());
		long otherId = idOf(create(admin, json("Dup Two", "0770000004")).andExpect(status().isCreated()));

		create(cashier, json("Someone", "0770000003"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("DUPLICATE"));
		mockMvc.perform(withAuth(put("/api/customers/" + otherId), cashier).contentType(MediaType.APPLICATION_JSON)
				.content(json("Dup Two", "0770000003")))
				.andExpect(status().isConflict());

		// Keeping your own phone is not a duplicate.
		mockMvc.perform(withAuth(put("/api/customers/" + otherId), cashier).contentType(MediaType.APPLICATION_JSON)
				.content(json("Dup Two Renamed", "0770000004")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Dup Two Renamed"));
	}

	@Test
	void searchMatchesNameOrPhone() throws Exception {
		mockMvc.perform(withAuth(get("/api/customers?search=kamal"), cashier))
				.andExpect(jsonPath("$.content[*].phone", hasItem("0771234567")));
		mockMvc.perform(withAuth(get("/api/customers?search=077 123"), cashier))
				.andExpect(jsonPath("$.content[*].name", hasItem("Kamal Silva")));
		mockMvc.perform(withAuth(get("/api/customers?search=zzz-nobody"), cashier))
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void onlyAdminDeactivatesAndCashierSeesOnlyActive() throws Exception {
		long id = idOf(create(admin, json("Inactive Soon", "0770000005")));

		mockMvc.perform(withAuth(patch("/api/customers/" + id + "/status"), cashier)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(withAuth(patch("/api/customers/" + id + "/status"), admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(withAuth(get("/api/customers?size=100&active=false"), cashier))
				.andExpect(jsonPath("$.content[*].active", everyItem(is(true))))
				.andExpect(jsonPath("$.content[*].phone", not(hasItem("0770000005"))));
		mockMvc.perform(withAuth(get("/api/customers/" + id), cashier))
				.andExpect(status().isNotFound());
		mockMvc.perform(withAuth(put("/api/customers/" + id), cashier).contentType(MediaType.APPLICATION_JSON)
				.content(json("Edited", "0770000005")))
				.andExpect(status().isNotFound());

		mockMvc.perform(withAuth(get("/api/customers?active=false&size=100"), admin))
				.andExpect(jsonPath("$.content[*].phone", hasItem("0770000005")));
		mockMvc.perform(withAuth(get("/api/customers/" + id), admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
	}

	@Test
	void unknownCustomerIs404() throws Exception {
		mockMvc.perform(withAuth(get("/api/customers/999999"), admin))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("NOT_FOUND"));
	}

	@Test
	void seededCustomersAreListedByName() throws Exception {
		mockMvc.perform(withAuth(get("/api/customers?size=5"), cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Ayesha Rahman"));
	}

	// --- helpers ---

	private ResultActions create(String bearer, String body) throws Exception {
		return mockMvc.perform(withAuth(post("/api/customers"), bearer)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static long idOf(ResultActions result) throws Exception {
		return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
	}

	private static String json(String name, String phone) {
		return "{\"name\":\"" + name + "\",\"phone\":\"" + phone + "\"}";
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
