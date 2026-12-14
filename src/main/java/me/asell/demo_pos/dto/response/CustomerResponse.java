package me.asell.demo_pos.dto.response;

import java.time.LocalDateTime;

public record CustomerResponse(
		Long id,
		String name,
		String phone,
		String email,
		String address,
		boolean active,
		LocalDateTime createdAt,
		LocalDateTime updatedAt) {
}
