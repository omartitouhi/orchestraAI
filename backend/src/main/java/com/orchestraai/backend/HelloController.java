package com.orchestraai.backend;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
class HelloController {

	private final AiServiceClient aiService;

	HelloController(AiServiceClient aiService) {
		this.aiService = aiService;
	}

	@PostMapping("/hello")
	AiServiceClient.Completion hello() {
		try {
			return aiService.complete("Say hello in French in one short sentence.");
		}
		catch (RestClientException ex) {
			// The AI service is unreachable or the model call failed: report it as an upstream error, not a 500.
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The AI service did not answer", ex);
		}
	}

}
