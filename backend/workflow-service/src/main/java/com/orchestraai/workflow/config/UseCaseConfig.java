package com.orchestraai.workflow.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.orchestraai.workflow.application.SchemaChecker;
import com.orchestraai.workflow.application.WorkflowStore;
import com.orchestraai.workflow.application.WorkflowUseCases;

/** The application layer knows nothing of Spring: its use cases are created here, with the adapters plugged in. */
@Configuration(proxyBeanMethods = false)
class UseCaseConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	@Bean
	WorkflowUseCases workflowUseCases(WorkflowStore store, SchemaChecker schema, Clock clock) {
		return new WorkflowUseCases(store, schema, clock);
	}

}
