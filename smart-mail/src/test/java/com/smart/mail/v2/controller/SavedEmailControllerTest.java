package com.smart.mail.v2.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.smart.mail.domain.EmailResponse;
import com.smart.mail.domain.SmartMailRequest;
import com.smart.mail.service.SmartMailService;
import com.smart.mail.service.exceptionhandling.GeminiResponseException;
import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.repository.SavedEmailRepository;

@SpringBootTest
@AutoConfigureMockMvc
class SavedEmailControllerTest {

	private static final String VALID_REQUEST = """
			{
			  "senderName": "Asha",
			  "receiverName": "Ravi",
			  "subject": "Leave request",
			  "context": "Two days off next week",
			  "tone": "Formal"
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private SavedEmailRepository savedEmailRepository;

	@MockitoBean
	private SmartMailService smartMailService;

	@BeforeEach
	void clearSavedEmails() {
		savedEmailRepository.deleteAll();
	}

	@Test
	void savesAndReturnsGeneratedEmail() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(email("Request for Leave", "Dear Ravi, ..."));

		ResultActions response = send(VALID_REQUEST).andExpect(status().isOk());

		assertThat(savedEmailRepository.findAll()).hasSize(1);
		SavedEmail saved = savedEmailRepository.findAll().get(0);
		assertThat(saved.getSubject()).isEqualTo("Request for Leave");
		assertThat(saved.getBody()).isEqualTo("Dear Ravi, ...");
		assertThat(saved.getTone()).isEqualTo("Formal");
		assertThat(saved.getCreatedAt()).isNotNull();

		response.andExpect(jsonPath("$.id").value(saved.getId()))
				.andExpect(jsonPath("$.subject").value("Request for Leave"))
				.andExpect(jsonPath("$.body").value("Dear Ravi, ..."))
				.andExpect(jsonPath("$.tone").value("Formal"))
				.andExpect(jsonPath("$.createdAt").isNotEmpty());
	}

	@Test
	void passesAllRequestFieldsToV1Service() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "Body"));

		send(VALID_REQUEST).andExpect(status().isOk());

		SmartMailRequest request = requestSentToV1();
		assertThat(request.getSenderName()).isEqualTo("Asha");
		assertThat(request.getReceiverName()).isEqualTo("Ravi");
		assertThat(request.getSubject()).isEqualTo("Leave request");
		assertThat(request.getContext()).isEqualTo("Two days off next week");
		assertThat(request.getTone()).isEqualTo("Formal");
	}

	@Test
	void sendsMissingOptionalFieldsAsEmptyText() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "Body"));

		send("""
				{"senderName": "Asha", "receiverName": "Ravi", "context": "Two days off"}
				""").andExpect(status().isOk());

		SmartMailRequest request = requestSentToV1();
		assertThat(request.getSubject()).isEmpty();
		assertThat(request.getTone()).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"receiverName\": \"Ravi\", \"context\": \"Two days off\"}",
			"{\"senderName\": \"Asha\", \"context\": \"Two days off\"}",
			"{\"senderName\": \"Asha\", \"receiverName\": \"Ravi\"}",
			"{\"senderName\": \" \", \"receiverName\": \"Ravi\", \"context\": \"Two days off\"}" })
	void rejectsMissingRequiredField(String request) throws Exception {
		send(request).andExpect(status().isBadRequest());

		verifyNoInteractions(smartMailService);
		assertNothingSaved();
	}

	@Test
	void namesEveryInvalidField() throws Exception {
		send("{\"senderName\": \"Asha\"}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request has invalid fields"))
				.andExpect(jsonPath("$.errors.length()").value(2))
				.andExpect(jsonPath("$.errors.receiverName").value("receiverName is required"))
				.andExpect(jsonPath("$.errors.context").value("context is required"));
	}

	@Test
	void rejectsToneLongerThan255Characters() throws Exception {
		send(requestWithTone("a".repeat(256))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors.tone").value("tone must be at most 255 characters"));

		verifyNoInteractions(smartMailService);
		assertNothingSaved();
	}

	@Test
	void savesToneOf255Characters() throws Exception {
		String tone = "a".repeat(255);
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "Body"));

		send(requestWithTone(tone)).andExpect(status().isOk()).andExpect(jsonPath("$.tone").value(tone));

		assertThat(savedEmailRepository.findAll()).extracting(SavedEmail::getTone).containsExactly(tone);
	}

	@Test
	void rejectsSubjectLongerThan1000Characters() throws Exception {
		send(requestWithSubject("a".repeat(1001))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors.subject").value("subject must be at most 1000 characters"));

		verifyNoInteractions(smartMailService);
		assertNothingSaved();
	}

	@Test
	void acceptsSubjectOf1000Characters() throws Exception {
		String subject = "a".repeat(1000);
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "Body"));

		send(requestWithSubject(subject)).andExpect(status().isOk());

		assertThat(requestSentToV1().getSubject()).isEqualTo(subject);
	}

	@Test
	void rejectsContextLongerThan10000Characters() throws Exception {
		send(requestWithContext("a".repeat(10_001))).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors.context").value("context must be at most 10000 characters"));

		verifyNoInteractions(smartMailService);
		assertNothingSaved();
	}

	@Test
	void acceptsContextOf10000Characters() throws Exception {
		String context = "a".repeat(10_000);
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "Body"));

		send(requestWithContext(context)).andExpect(status().isOk());

		assertThat(requestSentToV1().getContext()).isEqualTo(context);
	}

	@Test
	void savesGeneratedBodyOf100000Characters() throws Exception {
		String body = "a".repeat(100_000);
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", body));

		send(VALID_REQUEST).andExpect(status().isOk()).andExpect(jsonPath("$.body").value(body));

		assertThat(savedEmailRepository.findAll()).extracting(SavedEmail::getBody).containsExactly(body);
	}

	@Test
	void explainsWhenGeneratedBodyIsTooLongToSave() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", "a".repeat(100_001)));

		send(VALID_REQUEST).andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502))
				.andExpect(jsonPath("$.detail")
						.value("The generated email is too long to save. Please ask for a shorter email."));
		assertNothingSaved();
	}

	@Test
	void shortensGeneratedSubjectTo255Characters() throws Exception {
		String shortened = "a".repeat(255);
		when(smartMailService.generateEmail(any())).thenReturn(email("a".repeat(300), "Body"));

		send(VALID_REQUEST).andExpect(status().isOk()).andExpect(jsonPath("$.subject").value(shortened));

		assertThat(savedEmailRepository.findAll()).extracting(SavedEmail::getSubject).containsExactly(shortened);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "{ not json" })
	void rejectsUnreadableBody(String request) throws Exception {
		send(request).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request body is missing or is not valid JSON"));

		verifyNoInteractions(smartMailService);
		assertNothingSaved();
	}

	@Test
	void returnsBadGatewayWhenGeminiFails() throws Exception {
		when(smartMailService.generateEmail(any())).thenThrow(new GeminiResponseException("Gemini failed"));

		expectBadGateway(send(VALID_REQUEST));
		assertNothingSaved();
	}

	@Test
	void returnsBadGatewayWhenV1ThrowsRuntimeException() throws Exception {
		when(smartMailService.generateEmail(any())).thenThrow(new IllegalStateException("No candidates"));

		expectBadGateway(send(VALID_REQUEST));
		assertNothingSaved();
	}

	@Test
	void returnsBadGatewayWhenReplyCannotBeParsed() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(null);

		expectBadGateway(send(VALID_REQUEST));
		assertNothingSaved();
	}

	@Test
	void returnsBadGatewayWhenSubjectOrBodyIsMissing() throws Exception {
		when(smartMailService.generateEmail(any())).thenReturn(email("Subject", null), email(null, "Body"));

		expectBadGateway(send(VALID_REQUEST));
		expectBadGateway(send(VALID_REQUEST));
		assertNothingSaved();
	}

	private static String requestWithSubject(String subject) {
		return VALID_REQUEST.replace("Leave request", subject);
	}

	private static String requestWithContext(String context) {
		return VALID_REQUEST.replace("Two days off next week", context);
	}

	private static String requestWithTone(String tone) {
		return VALID_REQUEST.replace("Formal", tone);
	}

	private ResultActions send(String request) throws Exception {
		return mockMvc.perform(post("/v2/mail").contentType(MediaType.APPLICATION_JSON).content(request));
	}

	private void expectBadGateway(ResultActions response) throws Exception {
		response.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502))
				.andExpect(jsonPath("$.detail").value("Unable to generate email. Please try again."));
	}

	private SmartMailRequest requestSentToV1() throws Exception {
		ArgumentCaptor<SmartMailRequest> captor = ArgumentCaptor.forClass(SmartMailRequest.class);
		verify(smartMailService).generateEmail(captor.capture());
		return captor.getValue();
	}

	private void assertNothingSaved() {
		assertThat(savedEmailRepository.count()).isZero();
	}

	private static EmailResponse email(String subject, String body) {
		EmailResponse email = new EmailResponse();
		email.setSubject(subject);
		email.setBody(body);
		return email;
	}

}
