package me.asell.demo_pos.security;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.response.ApiErrorResponse;
import me.asell.demo_pos.exception.ErrorCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes {@link ApiErrorResponse} JSON for errors raised inside the security filter chain,
 * where {@code GlobalExceptionHandler} cannot reach.
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorWriter {

	private final JsonMapper jsonMapper;
	private final Clock clock;

	public void write(HttpServletResponse response, ErrorCode code, String message) throws IOException {
		ApiErrorResponse body = ApiErrorResponse.of(code, message, LocalDateTime.now(clock));
		response.setStatus(code.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		jsonMapper.writeValue(response.getOutputStream(), body);
	}
}
