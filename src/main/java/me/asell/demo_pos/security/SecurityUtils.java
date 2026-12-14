package me.asell.demo_pos.security;

import java.util.Optional;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Access to the logged-in user from the service layer (row-level rules and role-based
 * response shaping, e.g. hiding cost prices from cashiers).
 */
public final class SecurityUtils {

	private SecurityUtils() {
	}

	public static Optional<UserPrincipal> findCurrentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
			return Optional.of(principal);
		}
		return Optional.empty();
	}

	public static UserPrincipal currentUser() {
		return findCurrentUser()
				.orElseThrow(() -> new AuthenticationCredentialsNotFoundException("No authenticated user."));
	}

	public static boolean isAdmin() {
		return findCurrentUser().map(UserPrincipal::isAdmin).orElse(false);
	}
}
