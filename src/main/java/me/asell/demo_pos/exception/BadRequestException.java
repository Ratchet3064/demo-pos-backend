package me.asell.demo_pos.exception;

/** A request whose parameters do not make sense together, e.g. a date range that ends before it starts. */
public class BadRequestException extends BusinessException {

	public BadRequestException(String message) {
		super(ErrorCode.BAD_REQUEST, message);
	}
}
