package com.smart.mail.v2.domain;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"id", "subject", "body", "tone", "createdAt"})
public class SavedEmailResponse {

	private final Long id;

	private final String subject;

	private final String body;

	private final String tone;

	private final Instant createdAt;

	public SavedEmailResponse(SavedEmail savedEmail) {
		this.id = savedEmail.getId();
		this.subject = savedEmail.getSubject();
		this.body = savedEmail.getBody();
		this.tone = savedEmail.getTone();
		this.createdAt = savedEmail.getCreatedAt();
	}

	public Long getId() {
		return id;
	}

	public String getSubject() {
		return subject;
	}

	public String getBody() {
		return body;
	}

	public String getTone() {
		return tone;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
