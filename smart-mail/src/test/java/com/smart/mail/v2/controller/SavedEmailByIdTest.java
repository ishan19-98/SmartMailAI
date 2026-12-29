package com.smart.mail.v2.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.smart.mail.v2.domain.SavedEmail;
import com.smart.mail.v2.repository.SavedEmailRepository;

@SpringBootTest
@AutoConfigureMockMvc
class SavedEmailByIdTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private SavedEmailRepository savedEmailRepository;

	@BeforeEach
	void clearSavedEmails() {
		savedEmailRepository.deleteAll();
	}

	@Test
	void returnsTheRequestedEmail() throws Exception {
		SavedEmail wanted = save("Wanted");
		save("Other");

		mockMvc.perform(get("/v2/mail/{id}", wanted.getId())).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(wanted.getId()))
				.andExpect(jsonPath("$.subject").value("Wanted"))
				.andExpect(jsonPath("$.body").value("Body"))
				.andExpect(jsonPath("$.tone").value("Formal"))
				.andExpect(jsonPath("$.createdAt").isNotEmpty());
	}

	@Test
	void returnsNotFoundForUnknownId() throws Exception {
		long unknownId = save("Only email").getId() + 1;

		mockMvc.perform(get("/v2/mail/{id}", unknownId)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("No saved email with id " + unknownId));
	}

	@ParameterizedTest
	@ValueSource(strings = { "abc", "1.5", "99999999999999999999" })
	void rejectsInvalidId(String id) throws Exception {
		mockMvc.perform(get("/v2/mail/{id}", id)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request has invalid parameters"))
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors.id").value("id must be a valid whole number"));
	}

	private SavedEmail save(String subject) {
		SavedEmail email = new SavedEmail();
		email.setSubject(subject);
		email.setBody("Body");
		email.setTone("Formal");
		return savedEmailRepository.save(email);
	}

}
