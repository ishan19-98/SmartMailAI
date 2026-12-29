package com.smart.mail.v2.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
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
class SavedEmailListTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private SavedEmailRepository savedEmailRepository;

	@BeforeEach
	void clearSavedEmails() {
		savedEmailRepository.deleteAll();
	}

	@Test
	void returnsFiveNewestEmailsFirstByDefault() throws Exception {
		saveEmails(12);

		mockMvc.perform(get("/v2/mail")).andExpect(status().isOk())
				.andExpect(jsonPath("$.emails[*].subject").value(contains("Email 12", "Email 11", "Email 10",
						"Email 9", "Email 8")))
				.andExpect(jsonPath("$.emails[0].id").isNumber())
				.andExpect(jsonPath("$.emails[0].body").value("Body 12"))
				.andExpect(jsonPath("$.emails[0].tone").value("Formal"))
				.andExpect(jsonPath("$.emails[0].createdAt").isNotEmpty())
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(5))
				.andExpect(jsonPath("$.totalEmails").value(12))
				.andExpect(jsonPath("$.totalPages").value(3));
	}

	@Test
	void returnsRemainingEmailsOnLastPage() throws Exception {
		saveEmails(12);

		mockMvc.perform(get("/v2/mail").param("page", "2")).andExpect(status().isOk())
				.andExpect(jsonPath("$.emails[*].subject").value(contains("Email 2", "Email 1")))
				.andExpect(jsonPath("$.page").value(2));
	}

	@Test
	void returnsEmptyListWhenNothingIsSaved() throws Exception {
		mockMvc.perform(get("/v2/mail")).andExpect(status().isOk())
				.andExpect(jsonPath("$.emails").value(empty()))
				.andExpect(jsonPath("$.totalEmails").value(0))
				.andExpect(jsonPath("$.totalPages").value(0));
	}

	@Test
	void returnsEmptyListPastTheLastPage() throws Exception {
		saveEmails(1);

		// 429496729 is the highest page the endpoint accepts
		for (String page : new String[] { "1", "429496729" }) {
			mockMvc.perform(get("/v2/mail").param("page", page)).andExpect(status().isOk())
					.andExpect(jsonPath("$.emails").value(empty()))
					.andExpect(jsonPath("$.totalEmails").value(1));
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "-1", "abc", "429496730", "99999999999" })
	void rejectsInvalidPage(String page) throws Exception {
		mockMvc.perform(get("/v2/mail").param("page", page)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request has invalid parameters"))
				.andExpect(jsonPath("$.errors.page").value("page must be a whole number from 0 to 429496729"));
	}

	private void saveEmails(int count) {
		for (int i = 1; i <= count; i++) {
			SavedEmail email = new SavedEmail();
			email.setSubject("Email " + i);
			email.setBody("Body " + i);
			email.setTone("Formal");
			savedEmailRepository.save(email);
		}
	}

}
