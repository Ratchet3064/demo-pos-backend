package me.asell.demo_pos.exception;

public class OperationNotAllowedException extends BusinessException {

	public OperationNotAllowedException(String message) {
		super(ErrorCode.OPERATION_NOT_ALLOWED, message);
	}
}
