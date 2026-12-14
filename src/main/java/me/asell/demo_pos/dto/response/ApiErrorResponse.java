package me.asell.demo_pos.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import me.asell.demo_pos.exception.ErrorCode;

/**
 * The single error body returned by the API (spec §6.8).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
		LocalDateTime timestamp,
		int status,
		String error,
		String message,
		Map<String, String> fieldErrors) {

	public static ApiErrorResponse of(ErrorCode code, String message, LocalDateTime timestamp) {
		return of(code, message, null, timestamp);
	}

	public static ApiErrorResponse of(ErrorCode code, String message, Map<String, String> fieldErrors,
			LocalDateTime timestamp) {
		return new ApiErrorResponse(timestamp, code.status().value(), code.name(), message, fieldErrors);
	}
}
