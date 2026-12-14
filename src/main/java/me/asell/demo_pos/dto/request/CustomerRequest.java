package me.asell.demo_pos.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Create or update a customer (spec §4.4). The POS quick-add (FR-CUST-3) sends only name and phone.
 * Text is trimmed and blank optional fields become null before validation runs.
 */
public record CustomerRequest(
		@NotBlank @Size(max = 100) String name,
		@NotBlank @Pattern(regexp = "^0\\d{9}$", message = "must be 10 digits starting with 0") String phone,
		@Email @Size(max = 150) String email,
		@Size(max = 255) String address) {

	public CustomerRequest {
		name = name == null ? null : name.trim();
		phone = phone == null ? null : phone.trim();
		email = blankToNull(email);
		address = blankToNull(address);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
