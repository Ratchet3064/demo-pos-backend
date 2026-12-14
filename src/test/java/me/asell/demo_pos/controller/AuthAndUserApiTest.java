package me.asell.demo_pos.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end tests of login, JWT authorization, role rules, error format and CORS,
 * against the seeded demo users (admin / cashier) in an H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUserApiTest {

	private static final String FRONTEND_ORIGIN = "http://localhost:5173";

	@Autowired
	private MockMvc mockMvc;

	// --- Login ---

	@Test
	void loginReturnsBearerTokenAndUser() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresIn").value(28800))
				.andExpect(jsonPath("$.user.username").value("admin"))
				.andExpect(jsonPath("$.user.role").value("ADMIN"))
				.andExpect(jsonPath("$.user.passwordHash").doesNotExist());
	}

	@Test
	void loginWithWrongPasswordIs401() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.message").value("Invalid username or password."))
				.andExpect(jsonPath("$.timestamp").isNotEmpty());
	}

	@Test
	void loginWithBlankFieldsIs400WithFieldErrors() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"\",\"password\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.username").isNotEmpty())
				.andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
	}

	// --- JWT ---

	@Test
	void meWithoutTokenIs401() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
	}

	@Test
	void meWithInvalidTokenIs401() throws Exception {
		mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.token"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void meWithTokenReturnsCurrentUser() throws Exception {
		mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer("cashier", "cashier123")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("cashier"))
				.andExpect(jsonPath("$.role").value("CASHIER"));
	}

	// --- Roles ---

	@Test
	void cashierCannotManageUsers() throws Exception {
		mockMvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer("cashier", "cashier123")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("FORBIDDEN"));
	}

	@Test
	void cashierCannotOpenReports() throws Exception {
		mockMvc.perform(get("/api/reports/revenue").header(HttpHeaders.AUTHORIZATION, bearer("cashier", "cashier123")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanListUsersWithoutPasswordHashes() throws Exception {
		mockMvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer("admin", "admin123")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].username").value(hasItem("admin")))
				.andExpect(jsonPath("$[*].username").value(hasItem("cashier")))
				.andExpect(jsonPath("$[0].passwordHash").doesNotExist());
	}

	// --- User management rules ---

	@Test
	void adminCreatesUserAndDuplicateUsernameIs409() throws Exception {
		String admin = bearer("admin", "admin123");
		String body = "{\"fullName\":\"Nimal Perera\",\"username\":\"nimal\",\"password\":\"secret123\",\"role\":\"CASHIER\"}";

		mockMvc.perform(post("/api/users").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.active").value(true));

		mockMvc.perform(post("/api/users").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content(body.replace("\"nimal\"", "\"NIMAL\"")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("DUPLICATE"));
	}

	@Test
	void adminCannotDeactivateSelfOrChangeOwnRole() throws Exception {
		String admin = bearer("admin", "admin123");
		long adminId = currentUserId(admin);

		mockMvc.perform(patch("/api/users/" + adminId + "/status").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("OPERATION_NOT_ALLOWED"));

		mockMvc.perform(put("/api/users/" + adminId).header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"fullName\":\"System Administrator\",\"username\":\"admin\",\"role\":\"CASHIER\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("OPERATION_NOT_ALLOWED"));
	}

	@Test
	void deactivatedUserCannotLoginAndTheirTokenStopsWorking() throws Exception {
		String admin = bearer("admin", "admin123");
		String created = mockMvc.perform(post("/api/users").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"fullName\":\"Temp Cashier\",\"username\":\"temp.cashier\",\"password\":\"secret123\",\"role\":\"CASHIER\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		long tempId = ((Number) JsonPath.read(created, "$.id")).longValue();
		String tempToken = bearer("temp.cashier", "secret123");

		mockMvc.perform(patch("/api/users/" + tempId + "/status").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, tempToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"temp.cashier\",\"password\":\"secret123\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
	}

	@Test
	void unknownUserIs404() throws Exception {
		mockMvc.perform(get("/api/users/999999").header(HttpHeaders.AUTHORIZATION, bearer("admin", "admin123")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("NOT_FOUND"));
	}

	// --- CORS ---

	@Test
	void preflightFromFrontendIsAllowedWithoutToken() throws Exception {
		mockMvc.perform(options("/api/users")
				.header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN));
	}

	@Test
	void preflightFromUnknownOriginIsRejected() throws Exception {
		mockMvc.perform(options("/api/users")
				.header(HttpHeaders.ORIGIN, "http://evil.example")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}

	@Test
	void errorResponsesCarryCorsHeadersForFrontend() throws Exception {
		mockMvc.perform(get("/api/auth/me").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN))
				.andExpect(jsonPath("$.error").value(not("")));
	}

	// --- helpers ---

	private String bearer(String username, String password) throws Exception {
		String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(response, "$.token");
	}

	private long currentUserId(String bearerToken) throws Exception {
		String response = mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearerToken))
				.andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(response, "$.id")).longValue();
	}
}
