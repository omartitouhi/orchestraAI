package com.orchestraai.workflow.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

import com.orchestraai.workflow.domain.Workflow;
import com.orchestraai.workflow.domain.WorkflowGraphValidator;
import com.orchestraai.workflow.domain.WorkflowProblem;

/** Create, read, replace and delete workflows. Nothing is stored unless it passes the schema and the graph rules. */
public class WorkflowUseCases {

	private final WorkflowStore store;

	private final SchemaChecker schema;

	private final WorkflowGraphValidator graph = new WorkflowGraphValidator();

	private final Clock clock;

	public WorkflowUseCases(WorkflowStore store, SchemaChecker schema, Clock clock) {
		this.store = store;
		this.schema = schema;
		this.clock = clock;
	}

	public Workflow create(JsonNode definition) {
		check(definition);
		return this.store.save(Workflow.create(definition, now()));
	}

	public List<Workflow> list() {
		return this.store.findAll();
	}

	public Workflow get(UUID id) {
		return this.store.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));
	}

	public Workflow replace(UUID id, JsonNode definition) {
		Workflow current = get(id);
		check(definition);
		return this.store.save(current.replacedBy(definition, now()));
	}

	public void delete(UUID id) {
		get(id);
		this.store.deleteById(id);
	}

	private void check(JsonNode definition) {
		List<WorkflowProblem> problems = this.schema.check(definition);
		if (problems.isEmpty()) {
			problems = this.graph.validate(definition); // needs a document that matches the schema
		}
		if (!problems.isEmpty()) {
			throw new InvalidWorkflowException(problems);
		}
	}

	private Instant now() {
		return this.clock.instant().truncatedTo(ChronoUnit.MICROS); // PostgreSQL keeps microseconds
	}

}
