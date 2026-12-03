package com.orchestraai.execution.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.orchestraai.execution.application.LanguageModel;
import com.orchestraai.execution.application.LanguageModelException;
import com.orchestraai.execution.application.SayHello;

class HelloControllerTests {

	@Test
	void helloReturnsTheModelReply() {
		HelloController controller = new HelloController(
				new SayHello((prompt) -> new LanguageModel.Completion("Bonjour !", "ollama/llama3.2")));

		assertThat(controller.hello()).isEqualTo(new LanguageModel.Completion("Bonjour !", "ollama/llama3.2"));
	}

	@Test
	void modelFailureIsReportedAsBadGateway() {
		HelloController controller = new HelloController(new SayHello((prompt) -> {
			throw new LanguageModelException("The AI service did not answer", null);
		}));

		LanguageModelException failure = catchThrowableOfType(LanguageModelException.class, controller::hello);

		assertThat(controller.modelUnavailable(failure).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY.value());
	}

}
