package com.orchestraai.execution.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orchestraai.execution.application.LanguageModel;
import com.orchestraai.execution.application.LanguageModelException;
import com.orchestraai.execution.application.SayHello;

@RestController
class HelloController {

	private final SayHello sayHello;

	HelloController(SayHello sayHello) {
		this.sayHello = sayHello;
	}

	@PostMapping("/hello")
	LanguageModel.Completion hello() {
		return this.sayHello.run();
	}

	/** The model chain failed upstream: a 502, not a 500. */
	@ExceptionHandler
	ProblemDetail modelUnavailable(LanguageModelException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
	}

}
