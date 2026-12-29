package com.smart.mail.v2.exception;

/** Thrown when the email Gemini wrote is too long for the database. */
public class EmailTooLongException extends RuntimeException {

	public EmailTooLongException(int length, int maxLength) {
		super("Generated body has " + length + " characters, but at most " + maxLength + " can be saved");
	}

}
