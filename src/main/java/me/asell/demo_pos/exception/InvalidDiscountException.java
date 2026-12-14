package me.asell.demo_pos.exception;

public class InvalidDiscountException extends BusinessException {

	public InvalidDiscountException(String message) {
		super(ErrorCode.INVALID_DISCOUNT, message);
	}
}
