package com.orchestraai.execution.application;

/** End-to-end check of the model chain, behind the frontend's hello button. */
public class SayHello {

	private final LanguageModel model;

	public SayHello(LanguageModel model) {
		this.model = model;
	}

	public LanguageModel.Completion run() {
		return this.model.complete("Say hello in French in one short sentence.");
	}

}
