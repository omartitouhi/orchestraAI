package com.orchestraai.workflow.application;

import java.util.List;

import tools.jackson.databind.JsonNode;

import com.orchestraai.workflow.domain.WorkflowProblem;

/** Output port: checks a document against schemas/workflow.schema.json. Empty when it matches. */
public interface SchemaChecker {

	List<WorkflowProblem> check(JsonNode workflow);

}
