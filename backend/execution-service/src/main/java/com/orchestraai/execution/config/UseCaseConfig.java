package com.orchestraai.execution.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.orchestraai.execution.application.LanguageModel;
import com.orchestraai.execution.application.SayHello;

/** The application layer knows nothing of Spring: its use cases are created here, with the adapters plugged in. */
@Configuration(proxyBeanMethods = false)
class UseCaseConfig {

	@Bean
	SayHello sayHello(LanguageModel model) {
		return new SayHello(model);
	}

}
