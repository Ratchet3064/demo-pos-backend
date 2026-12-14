package me.asell.demo_pos.exception;

import lombok.Getter;

/**
 * Base class for expected business-rule failures. {@link GlobalExceptionHandler} turns it into
 * an {@code ApiErrorResponse} with the status of its {@link ErrorCode}.
 */
@Getter
public abstract class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	protected BusinessException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}
}
