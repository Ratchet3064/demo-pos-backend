package me.asell.demo_pos.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.Role;
import me.asell.demo_pos.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads demo data on first start (spec §9). Each section runs only when its table is empty.
 * Items, customers and orders are added here by their feature branches.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	@Override
	@Transactional
	public void run(String... args) {
		seedUsers();
	}

	private void seedUsers() {
		if (userRepository.count() > 0) {
			return;
		}
		userRepository.save(user("System Administrator", "admin", "admin123", Role.ADMIN));
		userRepository.save(user("Demo Cashier", "cashier", "cashier123", Role.CASHIER));
		log.warn("Created demo users 'admin' and 'cashier' with default passwords. Change them before real use.");
	}

	private User user(String fullName, String username, String rawPassword, Role role) {
		return User.builder()
				.fullName(fullName)
				.username(username)
				.passwordHash(passwordEncoder.encode(rawPassword))
				.role(role)
				.build();
	}
}
