package com.orchestraai.execution.application;

/** The AI service is unreachable or the model call failed. */
public class LanguageModelException extends RuntimeException {

	public LanguageModelException(String message, Throwable cause) {
		super(message, cause);
	}

}
