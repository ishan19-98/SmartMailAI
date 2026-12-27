package com.smart.mail.v2.domain;

import java.util.List;

import org.springframework.data.domain.Page;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"emails", "page", "size", "totalEmails", "totalPages"})
public class SavedEmailPageResponse {

	private final List<SavedEmailResponse> emails;

	private final int page;

	private final int size;

	private final long totalEmails;

	private final int totalPages;

	public SavedEmailPageResponse(Page<SavedEmail> savedEmails) {
		this.emails = savedEmails.map(SavedEmailResponse::new).getContent();
		this.page = savedEmails.getNumber();
		this.size = savedEmails.getSize();
		this.totalEmails = savedEmails.getTotalElements();
		this.totalPages = savedEmails.getTotalPages();
	}

	public List<SavedEmailResponse> getEmails() {
		return emails;
	}

	public int getPage() {
		return page;
	}

	public int getSize() {
		return size;
	}

	public long getTotalEmails() {
		return totalEmails;
	}

	public int getTotalPages() {
		return totalPages;
	}

}
