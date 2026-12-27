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

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON");
	}

	@ExceptionHandler(EmailGenerationException.class)
	public ProblemDetail handleEmailGenerationFailure(EmailGenerationException e) {
		logger.error("Email generation failed", e);
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Unable to generate email. Please try again.");
	}

}
