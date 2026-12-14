package me.asell.demo_pos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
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

/** Shop settings (spec §4.10, §6.7). Restores the seeded settings after each test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SettingsApiTest {

	private static final String SEEDED = """
			{"shopName":"Demo Retail Shop","address":"No. 25, Galle Road, Colombo 03",
			 "phone":"011 234 5678","receiptFooter":"Thank you! Come again."}
			""";

	@Autowired
	private MockMvc mockMvc;

	private String admin;
	private String cashier;

	@BeforeEach
	void logIn() throws Exception {
		admin = bearer("admin", "admin123");
		cashier = bearer("cashier", "cashier123");
	}

	@AfterEach
	void restore() throws Exception {
		save(admin, SEEDED).andExpect(status().isOk());
	}

	@Test
	void adminUpdatesSettingsAndEveryoneReadsThem() throws Exception {
		save(admin, """
				{"shopName":"  Corner Store  ","address":"  ","phone":"077 000 1111","receiptFooter":"Visit again!"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Corner Store"))
				.andExpect(jsonPath("$.address").doesNotExist())
				.andExpect(jsonPath("$.phone").value("077 000 1111"));

		mockMvc.perform(get("/api/settings/shop").header(HttpHeaders.AUTHORIZATION, cashier))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Corner Store"))
				.andExpect(jsonPath("$.address").doesNotExist())
				.andExpect(jsonPath("$.receiptFooter").value("Visit again!"));
	}

	@Test
	void onlyAnAdminCanChangeSettings() throws Exception {
		save(cashier, "{\"shopName\":\"Cashier Shop\"}").andExpect(status().isForbidden());
		mockMvc.perform(get("/api/settings/shop").header(HttpHeaders.AUTHORIZATION, cashier))
				.andExpect(jsonPath("$.shopName").value("Demo Retail Shop"));
	}

	@Test
	void shopNameIsRequiredAndLengthsAreChecked() throws Exception {
		save(admin, "{\"shopName\":\"   \"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.shopName").exists());
		save(admin, "{\"shopName\":\"Shop\",\"phone\":\"" + "1".repeat(21) + "\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.phone").exists());
	}

	private ResultActions save(String bearer, String body) throws Exception {
		return mockMvc.perform(put("/api/settings/shop").header(HttpHeaders.AUTHORIZATION, bearer)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String bearer(String username, String password) throws Exception {
		String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(response, "$.token");
	}
}
