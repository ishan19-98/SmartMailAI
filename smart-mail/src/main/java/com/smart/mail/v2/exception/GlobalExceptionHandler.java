package com.smart.mail.v2.exception;

import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.smart.mail.v2.service.SavedEmailService;

/** Handles errors for every v2 controller. Limited to v2 so the frozen v1 API keeps its behaviour. */
@RestControllerAdvice(basePackages = "com.smart.mail.v2")
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleInvalidFields(MethodArgumentNotValidException e) {
		Map<String, String> errors = new TreeMap<>();
		for (FieldError error : e.getBindingResult().getFieldErrors()) {
			errors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request has invalid fields");
		problem.setProperty("errors", errors);
		return problem;
	}

	// page is the only v2 parameter with a range check
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ProblemDetail handlePageOutOfRange(HandlerMethodValidationException e) {
		return invalidParameter("page");
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ProblemDetail handleParameterOfWrongType(MethodArgumentTypeMismatchException e) {
		return invalidParameter(e.getName());
	}

	@ExceptionHandler(SavedEmailNotFoundException.class)
	public ProblemDetail handleSavedEmailNotFound(SavedEmailNotFoundException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON");
	}

	@ExceptionHandler(EmailGenerationException.class)
	public ProblemDetail handleEmailGenerationFailure(EmailGenerationException e) {
		logger.error("Email generation failed", e);
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Unable to generate email. Please try again.");
	}

	@ExceptionHandler(EmailTooLongException.class)
	public ProblemDetail handleEmailTooLong(EmailTooLongException e) {
		logger.warn("Generated email was not saved: {}", e.getMessage());
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
				"The generated email is too long to save. Please ask for a shorter email.");
	}

	private ProblemDetail invalidParameter(String name) {
		String message = name.equals("page")
				? "page must be a whole number from 0 to " + Integer.MAX_VALUE / SavedEmailService.PAGE_SIZE
				: name + " must be a valid whole number";

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request has invalid parameters");
		problem.setProperty("errors", Map.of(name, message));
		return problem;
	}

}
