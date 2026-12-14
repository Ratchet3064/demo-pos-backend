package me.asell.demo_pos.dto.response;

/**
 * Login result. The frontend sends {@code token} as {@code Authorization: Bearer <token>}.
 *
 * @param expiresIn token lifetime in seconds
 */
public record AuthResponse(
		String token,
		String tokenType,
		long expiresIn,
		UserResponse user) {

	public static AuthResponse bearer(String token, long expiresIn, UserResponse user) {
		return new AuthResponse(token, "Bearer", expiresIn, user);
	}
}
