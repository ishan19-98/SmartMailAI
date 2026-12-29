package com.smart.mail.v2.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GenerateEmailRequest {

	@NotBlank(message = "senderName is required")
	private String senderName;
	
	@NotBlank(message = "receiverName is required")
	private String receiverName;
	
	@Size(max = 1000, message = "subject must be at most 1000 characters")
	private String subject;

	@NotBlank(message = "context is required")
	@Size(max = 10_000, message = "context must be at most 10000 characters")
	private String context;

	@Size(max = 255, message = "tone must be at most 255 characters")
	private String tone;

	public String getSenderName() {
		return senderName;
	}

	public void setSenderName(String senderName) {
		this.senderName = senderName;
	}

	public String getReceiverName() {
		return receiverName;
	}

	public void setReceiverName(String receiverName) {
		this.receiverName = receiverName;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public String getContext() {
		return context;
	}

	public void setContext(String context) {
		this.context = context;
	}

	public String getTone() {
		return tone;
	}

	public void setTone(String tone) {
		this.tone = tone;
	}

}
