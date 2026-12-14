package me.asell.demo_pos.exception;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.response.ApiErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Turns every exception thrown by controllers and services into an {@link ApiErrorResponse}.
 * Errors raised in the security filter chain (before a controller runs) are written by
 * {@code JwtAuthEntryPoint} and {@code CustomAccessDeniedHandler} in the same format.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

	private final Clock clock;

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException ex) {
		log.warn("Business rule rejected request: {} - {}", ex.getErrorCode(), ex.getMessage());
		return build(ex.getErrorCode(), ex.getMessage(), null);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		ex.getBindingResult().getGlobalErrors()
				.forEach(error -> fieldErrors.putIfAbsent(error.getObjectName(), error.getDefaultMessage()));
		return build(ErrorCode.VALIDATION_ERROR, "Validation failed. Check the highlighted fields.", fieldErrors);
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class })
	public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception ex) {
		log.debug("Malformed request: {}", ex.getMessage());
		return build(ErrorCode.BAD_REQUEST, "The request is malformed or has invalid parameter values.", null);
	}

	@ExceptionHandler(PropertyReferenceException.class)
	public ResponseEntity<ApiErrorResponse> handleBadSortProperty(PropertyReferenceException ex) {
		return build(ErrorCode.BAD_REQUEST, "Cannot sort by '" + ex.getPropertyName() + "'.", null);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
		log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
		return build(ErrorCode.DUPLICATE, "A record with the same unique value already exists.", null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException ex) {
		// Same message for unknown user, wrong password and deactivated account (no account enumeration).
		return build(ErrorCode.INVALID_CREDENTIALS, "Invalid username or password.", null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex) {
		return build(ErrorCode.FORBIDDEN, "You do not have permission to perform this action.", null);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNoResource(NoResourceFoundException ex) {
		return build(ErrorCode.NOT_FOUND, "The requested resource was not found.", null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		return build(ErrorCode.METHOD_NOT_ALLOWED, "HTTP method " + ex.getMethod() + " is not supported here.", null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return build(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred. Please try again.", null);
	}

	private ResponseEntity<ApiErrorResponse> build(ErrorCode code, String message, Map<String, String> fieldErrors) {
		ApiErrorResponse body = ApiErrorResponse.of(code, message, fieldErrors, LocalDateTime.now(clock));
		return ResponseEntity.status(code.status()).body(body);
	}
}
