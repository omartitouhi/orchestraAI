package com.orchestraai.workflow.application;

import java.util.List;

import com.orchestraai.workflow.domain.WorkflowProblem;

public class InvalidWorkflowException extends RuntimeException {

	private final transient List<WorkflowProblem> problems;

	InvalidWorkflowException(List<WorkflowProblem> problems) {
		super(problems.size() + " problem(s)");
		this.problems = problems;
	}

	public List<WorkflowProblem> problems() {
		return this.problems;
	}

}
