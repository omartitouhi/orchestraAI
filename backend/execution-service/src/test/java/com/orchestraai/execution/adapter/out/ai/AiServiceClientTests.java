package com.orchestraai.execution.adapter.out.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.orchestraai.execution.application.LanguageModel;
import com.orchestraai.execution.application.LanguageModelException;

class AiServiceClientTests {

	private final RestClient.Builder builder = RestClient.builder().baseUrl("http://ai-service:8000");

	private final MockRestServiceServer server = MockRestServiceServer.bindTo(this.builder).build();

	@Test
	void completeSendsPromptAndReadsReply() {
		this.server.expect(requestTo("http://ai-service:8000/llm/complete"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(content().json("{\"prompt\":\"Hi\"}"))
			.andRespond(withSuccess("{\"text\":\"Bonjour !\",\"model\":\"ollama/llama3.2\"}", MediaType.APPLICATION_JSON));

		LanguageModel.Completion reply = new AiServiceClient(this.builder).complete("Hi");

		assertThat(reply).isEqualTo(new LanguageModel.Completion("Bonjour !", "ollama/llama3.2"));
		this.server.verify();
	}

	@Test
	void aiServiceFailureBecomesALanguageModelException() {
		this.server.expect(requestTo("http://ai-service:8000/llm/complete"))
			.andRespond(withStatus(HttpStatus.BAD_GATEWAY).contentType(MediaType.APPLICATION_JSON)
				.body("{\"detail\":\"LLM call failed: no API key\"}"));

		assertThatThrownBy(() -> new AiServiceClient(this.builder).complete("Hi"))
			.isInstanceOf(LanguageModelException.class);
		this.server.verify();
	}

}
