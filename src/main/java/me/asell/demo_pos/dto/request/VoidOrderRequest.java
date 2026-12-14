package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Voiding needs a reason (spec FR-ORD-3). */
public record VoidOrderRequest(@NotBlank @Size(max = 255) String reason) {

	public VoidOrderRequest {
		reason = reason == null ? null : reason.trim();
	}
}
