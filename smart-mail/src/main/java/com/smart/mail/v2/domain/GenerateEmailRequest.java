package com.smart.mail.v2.domain;

import jakarta.validation.constraints.NotBlank;

public class GenerateEmailRequest {

	@NotBlank(message = "senderName is required")
	private String senderName;
	
	@NotBlank(message = "receiverName is required")
	private String receiverName;
	
	private String subject;

	@NotBlank(message = "context is required")
	private String context;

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
