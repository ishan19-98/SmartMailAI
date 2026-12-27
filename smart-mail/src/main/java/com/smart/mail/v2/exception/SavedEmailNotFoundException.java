package com.smart.mail.v2.exception;

public class SavedEmailNotFoundException extends RuntimeException {

	public SavedEmailNotFoundException(Long id) {
		super("No saved email with id " + id);
	}

}
