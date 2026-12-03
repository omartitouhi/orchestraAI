package com.orchestraai.execution.adapter.out.ai;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.orchestraai.execution.application.LanguageModel;
import com.orchestraai.execution.application.LanguageModelException;

/** LanguageModel over HTTP: POST /llm/complete on the AI service (ADR-001). */
@Component
class AiServiceClient implements LanguageModel {

	private final RestClient restClient;

	@Autowired
	AiServiceClient(@Value("${ai-service.url}") String baseUrl) {
		this(RestClient.builder().baseUrl(baseUrl));
	}

	AiServiceClient(RestClient.Builder builder) {
		this.restClient = builder.build();
	}

	@Override
	public Completion complete(String prompt) {
		try {
			return this.restClient.post()
				.uri("/llm/complete")
				.body(Map.of("prompt", prompt))
				.retrieve()
				.body(Completion.class);
		}
		catch (RestClientException ex) {
			throw new LanguageModelException("The AI service did not answer", ex);
		}
	}

}
