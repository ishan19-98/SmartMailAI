package com.smart.mail.v2.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmailPageResponse;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.service.SavedEmailService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("v2/mail")
public class SavedEmailController {

	private final SavedEmailService savedEmailService;

	public SavedEmailController(SavedEmailService savedEmailService) {
		this.savedEmailService = savedEmailService;
	}

	@PostMapping
	public SavedEmailResponse generateAndSaveEmail(@Valid @RequestBody GenerateEmailRequest request) {
		return savedEmailService.generateAndSave(request);
	}

	/** Pages start at 0. The database offset is an int, which limits the highest page. */
	@GetMapping
	public SavedEmailPageResponse getSavedEmails(
			@RequestParam(defaultValue = "0") @Min(0) @Max(Integer.MAX_VALUE / SavedEmailService.PAGE_SIZE) int page) {
		return savedEmailService.getSavedEmails(page);
	}

	@GetMapping("{id}")
	public SavedEmailResponse getSavedEmail(@PathVariable Long id) {
		return savedEmailService.getSavedEmail(id);
	}

}
