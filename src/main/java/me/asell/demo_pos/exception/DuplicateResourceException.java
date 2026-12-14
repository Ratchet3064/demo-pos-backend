package me.asell.demo_pos.exception;

public class DuplicateResourceException extends BusinessException {

	public DuplicateResourceException(String message) {
		super(ErrorCode.DUPLICATE, message);
	}
}
