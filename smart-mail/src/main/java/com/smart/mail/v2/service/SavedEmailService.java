package com.smart.mail.v2.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.smart.mail.domain.EmailResponse;
import com.smart.mail.domain.SmartMailRequest;
import com.smart.mail.service.SmartMailService;
import com.smart.mail.service.exceptionhandling.GeminiResponseException;
import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.repository.SavedEmailRepository;

@Service
public class SavedEmailService {

	private static final Logger logger = LoggerFactory.getLogger(SavedEmailService.class);

	private final SmartMailService smartMailService;

	private final SavedEmailRepository savedEmailRepository;

	public SavedEmailService(SmartMailService smartMailService, SavedEmailRepository savedEmailRepository) {
		this.smartMailService = smartMailService;
		this.savedEmailRepository = savedEmailRepository;
	}

	public SavedEmailResponse generateAndSave(GenerateEmailRequest request) {
		EmailResponse generated = generate(request);

		SavedEmail savedEmail = new SavedEmail();
		savedEmail.setSubject(generated.getSubject());
		savedEmail.setBody(generated.getBody());
		savedEmail.setTone(request.getTone());

		return new SavedEmailResponse(savedEmailRepository.save(savedEmail));
	}

	private EmailResponse generate(GenerateEmailRequest request) {
		EmailResponse generated;
		try {
			generated = smartMailService.generateEmail(toV1Request(request));
		} catch (GeminiResponseException | RuntimeException e) {
			// v1 also throws runtime exceptions, for example when Gemini is unreachable or returns no candidates
			logger.error("Email generation failed", e);
			throw generationFailed();
		}

		// v1 returns null when it cannot parse Gemini's reply
		if (generated == null || isBlank(generated.getSubject()) || isBlank(generated.getBody())) {
			logger.error("Gemini reply had no usable subject or body");
			throw generationFailed();
		}
		return generated;
	}

	private SmartMailRequest toV1Request(GenerateEmailRequest request) {
		SmartMailRequest v1Request = new SmartMailRequest();
		v1Request.setSenderName(request.getSenderName());
		v1Request.setReceiverName(request.getReceiverName());
		v1Request.setSubject(emptyIfNull(request.getSubject()));
		v1Request.setContext(request.getContext());
		v1Request.setTone(emptyIfNull(request.getTone()));
		return v1Request;
	}

	// v1 would write a null value into the prompt as the word "null"
	private String emptyIfNull(String value) {
		return value == null ? "" : value;
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private ResponseStatusException generationFailed() {
		return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to generate email");
	}

}
