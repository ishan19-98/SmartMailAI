package com.smart.mail.v2.exception;

/** Thrown when Gemini fails or gives no usable email. */
public class EmailGenerationException extends RuntimeException {

	public EmailGenerationException(String message) {
		super(message);
	}

	public EmailGenerationException(String message, Throwable cause) {
		super(message, cause);
	}

}
