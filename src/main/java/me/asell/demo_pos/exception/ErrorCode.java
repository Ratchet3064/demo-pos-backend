package me.asell.demo_pos.exception;

import org.springframework.http.HttpStatus;

/**
 * The {@code error} values of {@link me.asell.demo_pos.dto.response.ApiErrorResponse}
 * (spec §6.8), each with its HTTP status.
 */
public enum ErrorCode {
	VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
	BAD_REQUEST(HttpStatus.BAD_REQUEST),
	INVALID_DISCOUNT(HttpStatus.BAD_REQUEST),
	INSUFFICIENT_PAYMENT(HttpStatus.BAD_REQUEST),
	OPERATION_NOT_ALLOWED(HttpStatus.BAD_REQUEST),
	INVALID_STOCK_ADJUSTMENT(HttpStatus.BAD_REQUEST),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
	FORBIDDEN(HttpStatus.FORBIDDEN),
	NOT_FOUND(HttpStatus.NOT_FOUND),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
	DUPLICATE(HttpStatus.CONFLICT),
	INSUFFICIENT_STOCK(HttpStatus.CONFLICT),
	INVALID_STATE(HttpStatus.CONFLICT),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

	private final HttpStatus status;

	ErrorCode(HttpStatus status) {
		this.status = status;
	}

	public HttpStatus status() {
		return status;
	}
}
