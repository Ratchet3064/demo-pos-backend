package me.asell.demo_pos.exception;

public class InsufficientStockException extends BusinessException {

	public InsufficientStockException(String itemName, int available, int requested) {
		super(ErrorCode.INSUFFICIENT_STOCK, "Not enough stock for '" + itemName + "'. Available: " + available
				+ ", requested: " + requested + ".");
	}
}
