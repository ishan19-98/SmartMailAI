package com.smart.mail.v2.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.service.SavedEmailService;

import jakarta.validation.Valid;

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

}
