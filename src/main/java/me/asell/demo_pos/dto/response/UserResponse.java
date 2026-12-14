package me.asell.demo_pos.dto.response;

import java.time.LocalDateTime;

import me.asell.demo_pos.entity.enums.Role;

public record UserResponse(
		Long id,
		String fullName,
		String username,
		Role role,
		boolean active,
		LocalDateTime createdAt) {
}
