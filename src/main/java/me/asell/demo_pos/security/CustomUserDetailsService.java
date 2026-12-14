package me.asell.demo_pos.security;

import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads users for login and for every JWT-authenticated request, so a deactivated user's
 * existing token stops working on their next request.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	@Override
	@Transactional(readOnly = true)
	public UserPrincipal loadUserByUsername(String username) {
		return userRepository.findByUsernameIgnoreCase(username)
				.map(UserPrincipal::from)
				.orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
	}
}
