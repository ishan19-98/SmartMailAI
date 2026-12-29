package com.smart.mail.v2.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;

@Entity
public class SavedEmail {

	public static final int MAX_BODY_LENGTH = 100_000;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String subject;

	// Generated emails can be longer than the default 255 characters
	@Column(length = MAX_BODY_LENGTH)
	private String body;

	private String tone;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void setCreatedAtOnFirstSave() {
		createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public String getBody() {
		return body;
	}

	public void setBody(String body) {
		this.body = body;
	}

	public String getTone() {
		return tone;
	}

	public void setTone(String tone) {
		this.tone = tone;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
