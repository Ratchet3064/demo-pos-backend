package me.asell.demo_pos.config;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed binding for the {@code app.*} properties in application.properties.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
		@NotBlank String timezone,
		@NotNull @Valid Jwt jwt,
		@NotNull @Valid Cors cors,
		@NotNull @Valid Seed seed) {

	public record Jwt(
			@NotBlank(message = "must be set (environment variable APP_JWT_SECRET)") String secret,
			@Positive long expirationMs) {
	}

	public record Cors(@NotEmpty List<String> allowedOrigins) {
	}

	public record Seed(boolean enabled) {
	}
}
