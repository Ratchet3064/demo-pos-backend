package me.asell.demo_pos.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import me.asell.demo_pos.config.AppProperties;
import me.asell.demo_pos.entity.enums.Role;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

	private static final String SECRET = "ZGVtby1wb3MtdGVzdC1vbmx5LWp3dC1zZWNyZXQta2V5LTAxMjM0NTY3ODk=";
	private static final long EIGHT_HOURS_MS = Duration.ofHours(8).toMillis();
	private static final Instant NOW = Instant.parse("2026-12-14T04:00:00Z");
	private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");

	private final UserPrincipal admin = new UserPrincipal(1L, "admin", "hash", Role.ADMIN, true);

	@Test
	void issuedTokenYieldsUsername() {
		JwtService service = service(SECRET, Clock.fixed(NOW, COLOMBO));
		String token = service.generateToken(admin);

		assertThat(service.extractUsername(token)).contains("admin");
		assertThat(service.getExpirationSeconds()).isEqualTo(28800);
	}

	@Test
	void expiredTokenIsRejected() {
		String token = service(SECRET, Clock.fixed(NOW, COLOMBO)).generateToken(admin);
		JwtService later = service(SECRET, Clock.fixed(NOW.plus(Duration.ofHours(8)).plusSeconds(1), COLOMBO));

		assertThat(later.extractUsername(token)).isEmpty();
	}

	@Test
	void tamperedOrForeignTokenIsRejected() {
		JwtService service = service(SECRET, Clock.fixed(NOW, COLOMBO));
		String otherSecret = "YW5vdGhlci1zZWNyZXQta2V5LXRoYXQtaXMtbG9uZy1lbm91Z2gtMTIz";
		String foreign = service(otherSecret, Clock.fixed(NOW, COLOMBO)).generateToken(admin);

		assertThat(service.extractUsername(foreign)).isEmpty();
		assertThat(service.extractUsername("not-a-jwt")).isEmpty();
		assertThat(service.extractUsername("")).isEmpty();
	}

	@Test
	void shortSecretFailsFast() {
		assertThatThrownBy(() -> service("c2hvcnQ=", Clock.systemUTC()))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("at least 32 bytes");
	}

	private static JwtService service(String secret, Clock clock) {
		AppProperties properties = new AppProperties("Asia/Colombo",
				new AppProperties.Jwt(secret, EIGHT_HOURS_MS),
				new AppProperties.Cors(List.of("http://localhost:5173")),
				new AppProperties.Seed(false));
		return new JwtService(properties, clock);
	}
}
