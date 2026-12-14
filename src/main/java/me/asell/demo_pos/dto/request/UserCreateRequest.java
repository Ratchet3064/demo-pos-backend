package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import me.asell.demo_pos.entity.enums.Role;

public record UserCreateRequest(
		@NotBlank @Size(max = 100) String fullName,
		@NotBlank @Size(min = 3, max = 50)
		@Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "may contain only letters, digits, '.', '_' and '-'")
		String username,
		@NotBlank @Size(min = 6, max = 100) String password,
		@NotNull Role role) {

	@Override
	public String toString() {
		return "UserCreateRequest[fullName=" + fullName + ", username=" + username + ", password=****, role=" + role + "]";
	}
}
