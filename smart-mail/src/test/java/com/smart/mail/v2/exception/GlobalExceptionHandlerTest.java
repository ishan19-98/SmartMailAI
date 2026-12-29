package com.smart.mail.v2.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.smart.mail.v2.controller.SavedEmailController;
import com.smart.mail.v2.domain.GenerateEmailRequest;

class GlobalExceptionHandlerTest {

	private static final String PAGE_ERROR = "page must be a whole number from 0 to 429496729";

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void listsEachInvalidFieldOnceWithItsFirstError() throws Exception {
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(new GenerateEmailRequest(), "request");
		result.rejectValue("senderName", "NotBlank", "senderName is required");
		result.rejectValue("context", "NotBlank", "context is required");
		result.rejectValue("context", "Other", "another context error");
		MethodParameter parameter = new MethodParameter(
				SavedEmailController.class.getMethod("generateAndSaveEmail", GenerateEmailRequest.class), 0);

		ProblemDetail problem = handler.handleInvalidFields(new MethodArgumentNotValidException(parameter, result));

		assertProblem(problem, 400, "Request has invalid fields");
		assertErrors(problem, Map.of("senderName", "senderName is required", "context", "context is required"));
	}

	@Test
	void describesAnUnreadableBody() {
		ProblemDetail problem = handler.handleUnreadableBody(mock(HttpMessageNotReadableException.class));

		assertProblem(problem, 400, "Request body is missing or is not valid JSON");
	}

	@Test
	void describesAPageOutOfRange() {
		ProblemDetail problem = handler.handlePageOutOfRange(mock(HandlerMethodValidationException.class));

		assertProblem(problem, 400, "Request has invalid parameters");
		assertErrors(problem, Map.of("page", PAGE_ERROR));
	}

	@Test
	void describesAPageThatIsNotANumber() {
		ProblemDetail problem = handler.handleParameterOfWrongType(typeMismatch("page"));

		assertProblem(problem, 400, "Request has invalid parameters");
		assertErrors(problem, Map.of("page", PAGE_ERROR));
	}

	@Test
	void describesAnIdThatIsNotANumber() {
		ProblemDetail problem = handler.handleParameterOfWrongType(typeMismatch("id"));

		assertProblem(problem, 400, "Request has invalid parameters");
		assertErrors(problem, Map.of("id", "id must be a valid whole number"));
	}

	@Test
	void namesTheUnknownId() {
		ProblemDetail problem = handler.handleSavedEmailNotFound(new SavedEmailNotFoundException(7L));

		assertProblem(problem, 404, "No saved email with id 7");
	}

	@Test
	void hidesTheReasonForAGenerationFailure() {
		ProblemDetail problem = handler.handleEmailGenerationFailure(
				new EmailGenerationException("internal reason", new IllegalStateException("internal cause")));

		assertProblem(problem, 502, "Unable to generate email. Please try again.");
		assertThat(problem.getProperties()).isNull();
	}

	@Test
	void explainsThatTheEmailIsTooLong() {
		ProblemDetail problem = handler.handleEmailTooLong(new EmailTooLongException(100_001, 100_000));

		assertProblem(problem, 502, "The generated email is too long to save. Please ask for a shorter email.");
		assertThat(problem.getProperties()).isNull();
	}

	private static MethodArgumentTypeMismatchException typeMismatch(String name) {
		return new MethodArgumentTypeMismatchException("abc", Long.class, name, mock(MethodParameter.class),
				new NumberFormatException());
	}

	private static void assertProblem(ProblemDetail problem, int status, String detail) {
		assertThat(problem.getStatus()).isEqualTo(status);
		assertThat(problem.getDetail()).isEqualTo(detail);
	}

	private static void assertErrors(ProblemDetail problem, Map<String, String> errors) {
		assertThat(problem.getProperties()).containsEntry("errors", errors);
	}

}
