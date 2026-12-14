package me.asell.demo_pos.exception;

/** An action that does not fit the order's current status, e.g. voiding a voided order. */
public class InvalidOrderStateException extends BusinessException {

	public InvalidOrderStateException(String message) {
		super(ErrorCode.INVALID_STATE, message);
	}
}
