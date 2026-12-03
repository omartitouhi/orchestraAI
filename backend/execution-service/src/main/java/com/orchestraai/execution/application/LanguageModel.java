package com.orchestraai.execution.application;

/** Output port: a language model behind the AI service. Throws LanguageModelException when it cannot answer. */
public interface LanguageModel {

	Completion complete(String prompt);

	record Completion(String text, String model) {
	}

}
