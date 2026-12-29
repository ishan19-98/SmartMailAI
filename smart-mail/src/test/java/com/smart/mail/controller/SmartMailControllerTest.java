package com.smart.mail.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.smart.mail.domain.EmailResponse;
import com.smart.mail.domain.SmartMailRequest;
import com.smart.mail.service.SmartMailService;
import com.smart.mail.service.exceptionhandling.GeminiResponseException;

@WebMvcTest(SmartMailController.class)
class SmartMailControllerTest {

	private static final String VALID_REQUEST = """
			{
			  "senderName": "Asha",
			  "receiverName": "Ravi",
			  "subject": "Leave request",
			  "context": "Two days off next week",
			  "tone": "formal"
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SmartMailService smartMailService;

	@Test
	void returnsGeneratedEmail() throws Exception {
		EmailResponse email = new EmailResponse();
		email.setSubject("Request for Leave");
		email.setBody("Dear Ravi, ...");
		when(smartMailService.generateEmail(any())).thenReturn(email);

		mockMvc.perform(post("/mail").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.subject").value("Request for Leave"))
				.andExpect(jsonPath("$.body").value("Dear Ravi, ..."));
	}

	@Test
	void passesAllRequestFieldsToService() throws Exception {
		mockMvc.perform(post("/mail").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
				.andExpect(status().isOk());

		ArgumentCaptor<SmartMailRequest> captor = ArgumentCaptor.forClass(SmartMailRequest.class);
		verify(smartMailService).generateEmail(captor.capture());
		SmartMailRequest request = captor.getValue();
		assertThat(request.getSenderName()).isEqualTo("Asha");
		assertThat(request.getReceiverName()).isEqualTo("Ravi");
		assertThat(request.getSubject()).isEqualTo("Leave request");
		assertThat(request.getContext()).isEqualTo("Two days off next week");
		assertThat(request.getTone()).isEqualTo("formal");
	}

	@Test
	void rejectsMissingBody() throws Exception {
		mockMvc.perform(post("/mail").contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(smartMailService);
	}

	@Test
	void rejectsMalformedJson() throws Exception {
		mockMvc.perform(post("/mail").contentType(MediaType.APPLICATION_JSON).content("{ not json"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(smartMailService);
	}

	@Test
	void rejectsNonJsonContentType() throws Exception {
		mockMvc.perform(post("/mail").contentType(MediaType.TEXT_PLAIN).content("hello"))
				.andExpect(status().isUnsupportedMediaType());

		verifyNoInteractions(smartMailService);
	}

	// There is no exception handler yet, so the exception leaves the controller unhandled (a 500 on a real server)
	@Test
	void doesNotHandleGeminiFailure() throws Exception {
		when(smartMailService.generateEmail(any())).thenThrow(new GeminiResponseException("Gemini failed"));

		assertThatThrownBy(() -> mockMvc
				.perform(post("/mail").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST)))
				.hasCauseInstanceOf(GeminiResponseException.class)
				.hasRootCauseMessage("Gemini failed");
	}

}
