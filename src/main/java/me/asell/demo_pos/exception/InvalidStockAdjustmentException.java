package me.asell.demo_pos.exception;

public class InvalidStockAdjustmentException extends BusinessException {

	public InvalidStockAdjustmentException(String message) {
		super(ErrorCode.INVALID_STOCK_ADJUSTMENT, message);
	}
}
