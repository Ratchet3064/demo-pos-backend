package me.asell.demo_pos.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import me.asell.demo_pos.config.AppProperties;
import org.springframework.stereotype.Service;

/**
 * Issues and validates HS256 JWTs. Claims: {@code sub} = username, {@code uid} = user id,
 * {@code role} = ADMIN / CASHIER.
 */
@Service
public class JwtService {

	private static final int MIN_KEY_BYTES = 32;

	private final SecretKey key;
	private final long expirationMs;
	private final Clock clock;

	public JwtService(AppProperties properties, Clock clock) {
		this.key = buildKey(properties.jwt().secret());
		this.expirationMs = properties.jwt().expirationMs();
		this.clock = clock;
	}

	public String generateToken(UserPrincipal user) {
		Instant now = clock.instant();
		return Jwts.builder()
				.subject(user.getUsername())
				.claim("uid", user.getId())
				.claim("role", user.getRole().name())
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusMillis(expirationMs)))
				.signWith(key)
				.compact();
	}

	/**
	 * Returns the username if the token has a valid signature and has not expired.
	 */
	public Optional<String> extractUsername(String token) {
		try {
			String subject = Jwts.parser()
					.verifyWith(key)
					.clock(() -> Date.from(clock.instant()))
					.build()
					.parseSignedClaims(token)
					.getPayload()
					.getSubject();
			return Optional.ofNullable(subject);
		}
		catch (JwtException | IllegalArgumentException ex) {
			return Optional.empty();
		}
	}

	public long getExpirationSeconds() {
		return expirationMs / 1000;
	}

	private static SecretKey buildKey(String base64Secret) {
		byte[] bytes;
		try {
			bytes = Decoders.BASE64.decode(base64Secret);
		}
		catch (RuntimeException ex) {
			throw new IllegalStateException("app.jwt.secret (APP_JWT_SECRET) must be Base64-encoded.", ex);
		}
		if (bytes.length < MIN_KEY_BYTES) {
			throw new IllegalStateException(
					"app.jwt.secret (APP_JWT_SECRET) must decode to at least " + MIN_KEY_BYTES + " bytes.");
		}
		return Keys.hmacShaKeyFor(bytes);
	}
}
