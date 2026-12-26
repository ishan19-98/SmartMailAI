	package com.smart.mail;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.web.client.RestTemplate;

/**
 * Protects the frozen v1 API that the UI depends on. Runs the real controller and service;
 * only the HTTP call to Gemini is mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
class V1MailSafetyTest {

	// Same fields as sendMail() in smart-mail-ui/src/services/mailService.js
	private static final String UI_REQUEST = """
			{
			  "senderName": "Asha",
			  "receiverName": "Ravi",
			  "subject": "Leave request",
			  "context": "Two days off next week",
			  "tone": "Formal"
			}
			""";

	// Gemini often wraps the JSON it returns in a Markdown code fence
	private static final String GEMINI_RESPONSE = """
			{
			  "candidates": [
			    {
			      "content": {
			        "parts": [
			          { "text": "```json\\n{\\"subject\\": \\"Request for Leave\\", \\"body\\": \\"Dear Ravi,\\\\nI need two days off.\\"}\\n```" }
			        ],
			        "role": "model"
			      },
			      "finishReason": "STOP",
			      "index": 0
			    }
			  ]
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${com.external.geminiai.api.endpoint}")
	private String geminiEndpoint;

	@Test
	void uiRequestReturnsSubjectAndBody() throws Exception {
		MockRestServiceServer gemini = MockRestServiceServer.createServer(restTemplate);
		gemini.expect(requestTo(startsWith(geminiEndpoint)))
				.andExpect(method(HttpMethod.POST))
				.andExpect(jsonPath("$.contents[0].parts[0].text", allOf(
						containsString("Asha"),
						containsString("Ravi"),
						containsString("Leave request"),
						containsString("Two days off next week"),
						containsString("Formal"))))
				.andRespond(withSuccess(GEMINI_RESPONSE, MediaType.APPLICATION_JSON));

		mockMvc.perform(post("/mail").contentType(MediaType.APPLICATION_JSON).content(UI_REQUEST))
				.andExpect(status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.subject").value("Request for Leave"))
				.andExpect(MockMvcResultMatchers.jsonPath("$.body").value("Dear Ravi,\nI need two days off."));

		gemini.verify();
	}

}
