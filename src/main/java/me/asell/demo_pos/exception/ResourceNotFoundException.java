package me.asell.demo_pos.exception;

public class ResourceNotFoundException extends BusinessException {

	public ResourceNotFoundException(String resourceName, Object id) {
		super(ErrorCode.NOT_FOUND, resourceName + " not found with id " + id + ".");
	}
}
