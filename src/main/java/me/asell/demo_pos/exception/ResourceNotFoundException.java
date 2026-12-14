package me.asell.demo_pos.exception;

public class ResourceNotFoundException extends BusinessException {

	public ResourceNotFoundException(String resourceName, Object id) {
		this(resourceName + " not found with id " + id + ".");
	}

	public ResourceNotFoundException(String message) {
		super(ErrorCode.NOT_FOUND, message);
	}
}
