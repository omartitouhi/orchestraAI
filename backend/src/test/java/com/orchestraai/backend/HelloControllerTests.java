package com.orchestraai.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class HelloControllerTests {

	private final RestClient.Builder builder = RestClient.builder().baseUrl("http://ai-service:8000");

	private final MockRestServiceServer server = MockRestServiceServer.bindTo(this.builder).build();

	private final HelloController controller = new HelloController(new AiServiceClient(this.builder));

	@Test
	void helloReturnsTheModelReply() {
		this.server.expect(requestTo("http://ai-service:8000/llm/complete"))
			.andRespond(withSuccess("{\"text\":\"Bonjour !\",\"model\":\"ollama/llama3.2\"}", MediaType.APPLICATION_JSON));

		assertThat(this.controller.hello()).isEqualTo(new AiServiceClient.Completion("Bonjour !", "ollama/llama3.2"));
		this.server.verify();
	}

	@Test
	void helloReportsAnAiServiceFailureAsBadGateway() {
		this.server.expect(requestTo("http://ai-service:8000/llm/complete"))
			.andRespond(withStatus(HttpStatus.BAD_GATEWAY).contentType(MediaType.APPLICATION_JSON)
				.body("{\"detail\":\"LLM call failed: no API key\"}"));

		assertThatThrownBy(this.controller::hello).isInstanceOfSatisfying(ResponseStatusException.class,
				(ex) -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
		this.server.verify();
	}

}
