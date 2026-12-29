package com.smart.mail.v2.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.smart.mail.service.impl.SmartMailServiceImpl;
import com.smart.mail.v2.domain.GenerateEmailRequest;
import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.domain.SavedEmailPageResponse;
import com.smart.mail.v2.domain.SavedEmailResponse;
import com.smart.mail.v2.exception.EmailGenerationException;
import com.smart.mail.v2.exception.EmailTooLongException;
import com.smart.mail.v2.exception.SavedEmailNotFoundException;
import com.smart.mail.v2.repository.SavedEmailRepository;

import tools.jackson.databind.ObjectMapper;

/** Uses the real v1 service with a mocked Gemini HTTP response, and a mocked repository. */
@ExtendWith(MockitoExtension.class)
class SavedEmailServiceTest {

	private static final String GEMINI_URL = "https://gemini.test/generate";

	@Mock
	private SavedEmailRepository savedEmailRepository;

	private MockRestServiceServer gemini;

	private SavedEmailService savedEmailService;

	@BeforeEach
	void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		gemini = MockRestServiceServer.createServer(restTemplate);

		SmartMailServiceImpl smartMailService = new SmartMailServiceImpl(restTemplate);
		ReflectionTestUtils.setField(smartMailService, "uri", GEMINI_URL);
		ReflectionTestUtils.setField(smartMailService, "API_KEY", "test-key");

		savedEmailService = new SavedEmailService(smartMailService, savedEmailRepository);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"subject\": \"Request for Leave\", \"body\": \"Dear Ravi\"}",
			"```json\n{\"subject\": \"Request for Leave\", \"body\": \"Dear Ravi\"}\n```" })
	void savesTheEmailGeminiReturns(String geminiText) {
		expectGeminiCall().andRespond(withSuccess(geminiReply(geminiText), MediaType.APPLICATION_JSON));
		when(savedEmailRepository.save(any())).then(returnsFirstArg());

		SavedEmailResponse response = savedEmailService.generateAndSave(request("Leave request", "Formal"));

		ArgumentCaptor<SavedEmail> saved = ArgumentCaptor.forClass(SavedEmail.class);
		verify(savedEmailRepository).save(saved.capture());
		assertThat(saved.getValue().getSubject()).isEqualTo("Request for Leave");
		assertThat(saved.getValue().getBody()).isEqualTo("Dear Ravi");
		assertThat(saved.getValue().getTone()).isEqualTo("Formal");
		assertThat(response.getSubject()).isEqualTo("Request for Leave");
		assertThat(response.getBody()).isEqualTo("Dear Ravi");
		assertThat(response.getTone()).isEqualTo("Formal");
		gemini.verify();
	}

	@Test
	void putsAllRequestFieldsInThePrompt() {
		expectGeminiCall()
				.andExpect(jsonPath("$.contents[0].parts[0].text", allOf(
						containsString("Asha"),
						containsString("Ravi"),
						containsString("Leave request"),
						containsString("Two days off"),
						containsString("Formal"))))
				.andRespond(withSuccess(validReply(), MediaType.APPLICATION_JSON));
		when(savedEmailRepository.save(any())).then(returnsFirstArg());

		savedEmailService.generateAndSave(request("Leave request", "Formal"));

		gemini.verify();
	}

	@Test
	void doesNotPutTheWordNullInThePromptForMissingOptionalFields() {
		expectGeminiCall()
				.andExpect(jsonPath("$.contents[0].parts[0].text", not(containsString("null"))))
				.andRespond(withSuccess(validReply(), MediaType.APPLICATION_JSON));
		when(savedEmailRepository.save(any())).then(returnsFirstArg());

		savedEmailService.generateAndSave(request(null, null));

		gemini.verify();
	}

	@ParameterizedTest
	@ValueSource(ints = { 400, 429, 500, 503 })
	void failsWithoutSavingWhenGeminiReturnsAnError(int status) {
		expectGeminiCall().andRespond(withStatus(HttpStatus.valueOf(status)));

		assertThatThrownBy(() -> savedEmailService.generateAndSave(request("Leave request", "Formal")))
				.isInstanceOf(EmailGenerationException.class)
				.hasMessage("Call to Gemini failed")
				.hasCauseInstanceOf(RestClientException.class);
		verifyNoInteractions(savedEmailRepository);
	}

	@Test
	void failsWithoutSavingWhenGeminiReturnsNoCandidates() {
		expectGeminiCall().andRespond(withSuccess("{\"candidates\": []}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> savedEmailService.generateAndSave(request("Leave request", "Formal")))
				.isInstanceOf(EmailGenerationException.class)
				.hasMessage("Call to Gemini failed");
		verifyNoInteractions(savedEmailRepository);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"Sorry, I cannot help with that",
			"{\"body\": \"Dear Ravi\"}",
			"{\"subject\": \" \", \"body\": \"Dear Ravi\"}",
			"{\"subject\": \"Request for Leave\"}",
			"{\"subject\": \"Request for Leave\", \"body\": \"\"}" })
	void failsWithoutSavingWhenTheReplyHasNoUsableEmail(String geminiText) {
		expectGeminiCall().andRespond(withSuccess(geminiReply(geminiText), MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> savedEmailService.generateAndSave(request("Leave request", "Formal")))
				.isInstanceOf(EmailGenerationException.class)
				.hasMessage("Gemini reply had no usable subject or body");
		verifyNoInteractions(savedEmailRepository);
	}

	@Test
	void failsWithoutSavingWhenTheBodyIsTooLong() {
		String geminiText = "{\"subject\": \"Subject\", \"body\": \"" + "a".repeat(100_001) + "\"}";
		expectGeminiCall().andRespond(withSuccess(geminiReply(geminiText), MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> savedEmailService.generateAndSave(request("Leave request", "Formal")))
				.isInstanceOf(EmailTooLongException.class)
				.hasMessage("Generated body has 100001 characters, but at most 100000 can be saved");
		verifyNoInteractions(savedEmailRepository);
	}

	@Test
	void requestsFiveEmailsNewestFirst() {
		PageRequest expected = PageRequest.of(2, 5, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
		when(savedEmailRepository.findAll(any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(savedEmail("Subject")), expected, 11));

		SavedEmailPageResponse response = savedEmailService.getSavedEmails(2);

		verify(savedEmailRepository).findAll(expected);
		assertThat(response.getEmails()).extracting(SavedEmailResponse::getSubject).containsExactly("Subject");
		assertThat(response.getPage()).isEqualTo(2);
		assertThat(response.getSize()).isEqualTo(5);
		assertThat(response.getTotalEmails()).isEqualTo(11);
		assertThat(response.getTotalPages()).isEqualTo(3);
	}

	@Test
	void returnsTheEmailWithTheGivenId() {
		when(savedEmailRepository.findById(7L)).thenReturn(Optional.of(savedEmail("Subject")));

		assertThat(savedEmailService.getSavedEmail(7L).getSubject()).isEqualTo("Subject");
	}

	@Test
	void failsWhenTheIdIsUnknown() {
		when(savedEmailRepository.findById(7L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> savedEmailService.getSavedEmail(7L))
				.isInstanceOf(SavedEmailNotFoundException.class)
				.hasMessage("No saved email with id 7");
	}

	private ResponseActions expectGeminiCall() {
		return gemini.expect(requestTo(GEMINI_URL + "?key=test-key")).andExpect(method(HttpMethod.POST));
	}

	private static String validReply() {
		return geminiReply("{\"subject\": \"Subject\", \"body\": \"Body\"}");
	}

	private static String geminiReply(String text) {
		return new ObjectMapper().writeValueAsString(Map.of("candidates", List.of(Map.of(
				"content", Map.of("role", "model", "parts", List.of(Map.of("text", text))),
				"finishReason", "STOP",
				"index", 0))));
	}

	private static GenerateEmailRequest request(String subject, String tone) {
		GenerateEmailRequest request = new GenerateEmailRequest();
		request.setSenderName("Asha");
		request.setReceiverName("Ravi");
		request.setSubject(subject);
		request.setContext("Two days off");
		request.setTone(tone);
		return request;
	}

	private static SavedEmail savedEmail(String subject) {
		SavedEmail email = new SavedEmail();
		email.setSubject(subject);
		email.setBody("Body");
		email.setTone("Formal");
		return email;
	}

}
