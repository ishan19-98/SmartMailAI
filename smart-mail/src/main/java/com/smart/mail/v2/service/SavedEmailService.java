package com.smart.mail.v2.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.smart.mail.domain.EmailResponse;
import com.smart.mail.domain.SmartMailRequest;
import com.smart.mail.service.SmartMailService;
import com.smart.mail.service.exceptionhandling.GeminiResponseException;
import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.domain.SavedEmailPageResponse;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.exception.EmailGenerationException;
import com.smart.mail.v2.exception.EmailTooLongException;
import com.smart.mail.v2.exception.SavedEmailNotFoundException;
import com.smart.mail.v2.repository.SavedEmailRepository;

@Service
public class SavedEmailService {

	public static final int PAGE_SIZE = 5;

	// Matches the default length of the subject column
	private static final int MAX_SUBJECT_LENGTH = 255;

	// id decides the order of emails saved at the same instant
	private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

	private final SmartMailService smartMailService;

	private final SavedEmailRepository savedEmailRepository;

	public SavedEmailService(SmartMailService smartMailService, SavedEmailRepository savedEmailRepository) {
		this.smartMailService = smartMailService;
		this.savedEmailRepository = savedEmailRepository;
	}

	public SavedEmailResponse generateAndSave(GenerateEmailRequest request) {
		EmailResponse generated = generate(request);
		checkBodyFits(generated.getBody());

		SavedEmail savedEmail = new SavedEmail();
		savedEmail.setSubject(shortenSubject(generated.getSubject()));
		savedEmail.setBody(generated.getBody());
		savedEmail.setTone(request.getTone());

		return new SavedEmailResponse(savedEmailRepository.save(savedEmail));
	}

	public SavedEmailPageResponse getSavedEmails(int page) {
		return new SavedEmailPageResponse(savedEmailRepository.findAll(PageRequest.of(page, PAGE_SIZE, NEWEST_FIRST)));
	}

	public SavedEmailResponse getSavedEmail(Long id) {
		return savedEmailRepository.findById(id).map(SavedEmailResponse::new)
				.orElseThrow(() -> new SavedEmailNotFoundException(id));
	}

	private EmailResponse generate(GenerateEmailRequest request) {
		EmailResponse generated;
		try {
			generated = smartMailService.generateEmail(toV1Request(request));
		} catch (GeminiResponseException | RuntimeException e) {
			// v1 also throws runtime exceptions, for example when Gemini is unreachable or returns no candidates
			throw new EmailGenerationException("Call to Gemini failed", e);
		}

		// v1 returns null when it cannot parse Gemini's reply
		if (generated == null || isBlank(generated.getSubject()) || isBlank(generated.getBody())) {
			throw new EmailGenerationException("Gemini reply had no usable subject or body");
		}
		return generated;
	}

	// A shortened body would be an incomplete email, so reject it instead
	private void checkBodyFits(String body) {
		if (body.length() > SavedEmail.MAX_BODY_LENGTH) {
			throw new EmailTooLongException(body.length(), SavedEmail.MAX_BODY_LENGTH);
		}
	}

	// The user cannot correct a subject Gemini wrote, so shorten it instead of losing the email
	private String shortenSubject(String subject) {
		return subject.length() <= MAX_SUBJECT_LENGTH ? subject : subject.substring(0, MAX_SUBJECT_LENGTH);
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

}
