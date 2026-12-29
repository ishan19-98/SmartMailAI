package com.smart.mail.v2.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.domain.SavedEmailPageResponse;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.service.SavedEmailService;

/** Checks only that the controller delegates. Routes, validation and JSON are covered by the MockMvc tests. */
@ExtendWith(MockitoExtension.class)
class SavedEmailControllerUnitTest {

	@Mock
	private SavedEmailService savedEmailService;

	@InjectMocks
	private SavedEmailController savedEmailController;

	@Test
	void returnsTheGeneratedEmail() {
		GenerateEmailRequest request = new GenerateEmailRequest();
		SavedEmailResponse expected = new SavedEmailResponse(new SavedEmail());
		when(savedEmailService.generateAndSave(request)).thenReturn(expected);

		assertThat(savedEmailController.generateAndSaveEmail(request)).isSameAs(expected);
	}

	@Test
	void returnsTheRequestedPage() {
		SavedEmailPageResponse expected = new SavedEmailPageResponse(Page.empty());
		when(savedEmailService.getSavedEmails(3)).thenReturn(expected);

		assertThat(savedEmailController.getSavedEmails(3)).isSameAs(expected);
	}

	@Test
	void returnsTheRequestedEmail() {
		SavedEmailResponse expected = new SavedEmailResponse(new SavedEmail());
		when(savedEmailService.getSavedEmail(7L)).thenReturn(expected);

		assertThat(savedEmailController.getSavedEmail(7L)).isSameAs(expected);
	}

}
