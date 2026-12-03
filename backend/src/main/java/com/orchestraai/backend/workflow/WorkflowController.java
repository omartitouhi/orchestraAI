package com.orchestraai.backend.workflow;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** CRUD on workflows. The request body is the workflow document itself. */
@RestController
@RequestMapping("/workflows")
class WorkflowController {

	private final WorkflowRepository workflows;

	private final WorkflowSchemaValidator schema;

	private final WorkflowGraphValidator graph;

	private final JsonMapper json;

	WorkflowController(WorkflowRepository workflows, WorkflowSchemaValidator schema, WorkflowGraphValidator graph,
			JsonMapper json) {
		this.workflows = workflows;
		this.schema = schema;
		this.graph = graph;
		this.json = json;
	}

	@PostMapping
	ResponseEntity<WorkflowResponse> create(@RequestBody JsonNode definition) {
		check(definition);
		Workflow saved = this.workflows.save(new Workflow(definition.get("name").asString(), definition.toString()));
		return ResponseEntity.created(URI.create("/workflows/" + saved.getId())).body(toResponse(saved));
	}

	@GetMapping
	List<WorkflowResponse> list() {
		return this.workflows.findAll().stream().map(this::toResponse).toList();
	}

	@GetMapping("/{id}")
	WorkflowResponse get(@PathVariable UUID id) {
		return toResponse(find(id));
	}

	@PutMapping("/{id}")
	WorkflowResponse update(@PathVariable UUID id, @RequestBody JsonNode definition) {
		Workflow workflow = find(id);
		check(definition);
		workflow.update(definition.get("name").asString(), definition.toString());
		return toResponse(this.workflows.saveAndFlush(workflow));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable UUID id) {
		this.workflows.delete(find(id));
	}

	@ExceptionHandler
	ProblemDetail invalidWorkflow(InvalidWorkflowException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"The workflow is not valid");
		problem.setProperty("errors", ex.problems);
		return problem;
	}

	private void check(JsonNode definition) {
		List<WorkflowProblem> problems = this.schema.validate(definition);
		if (problems.isEmpty()) {
			problems = this.graph.validate(definition); // needs a document that matches the schema
		}
		if (!problems.isEmpty()) {
			throw new InvalidWorkflowException(problems);
		}
	}

	private Workflow find(UUID id) {
		return this.workflows.findById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No workflow " + id));
	}

	private WorkflowResponse toResponse(Workflow workflow) {
		return new WorkflowResponse(workflow.getId(), workflow.getName(), this.json.readTree(workflow.getDefinition()),
				workflow.getCreatedAt(), workflow.getUpdatedAt());
	}

	record WorkflowResponse(UUID id, String name, JsonNode definition, Instant createdAt, Instant updatedAt) {
	}

	static class InvalidWorkflowException extends RuntimeException {

		private final transient List<WorkflowProblem> problems;

		InvalidWorkflowException(List<WorkflowProblem> problems) {
			super(problems.size() + " problem(s)");
			this.problems = problems;
		}

	}

}
