package me.asell.demo_pos.security;

import java.util.Collection;
import java.util.List;

import lombok.Getter;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.entity.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The authenticated user stored in the SecurityContext.
 */
@Getter
public class UserPrincipal implements UserDetails {

	private final Long id;
	private final String username;
	private final String password;
	private final Role role;
	private final boolean active;

	public UserPrincipal(Long id, String username, String password, Role role, boolean active) {
		this.id = id;
		this.username = username;
		this.password = password;
		this.role = role;
		this.active = active;
	}

	public static UserPrincipal from(User user) {
		return new UserPrincipal(user.getId(), user.getUsername(), user.getPasswordHash(), user.getRole(),
				user.isActive());
	}

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority(role.authority()));
	}

	@Override
	public boolean isEnabled() {
		return active;
	}
}
