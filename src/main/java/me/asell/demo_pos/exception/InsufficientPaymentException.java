package me.asell.demo_pos.exception;

public class InsufficientPaymentException extends BusinessException {

	public InsufficientPaymentException(String message) {
		super(ErrorCode.INSUFFICIENT_PAYMENT, message);
	}
}
