package com.orchestraai.workflow.adapter.in.web;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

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

import com.orchestraai.workflow.application.InvalidWorkflowException;
import com.orchestraai.workflow.application.WorkflowNotFoundException;
import com.orchestraai.workflow.application.WorkflowUseCases;
import com.orchestraai.workflow.domain.Workflow;

/** CRUD on workflows. The request body is the workflow document itself. */
@RestController
@RequestMapping("/workflows")
class WorkflowController {

	private final WorkflowUseCases workflows;

	WorkflowController(WorkflowUseCases workflows) {
		this.workflows = workflows;
	}

	@PostMapping
	ResponseEntity<WorkflowResponse> create(@RequestBody JsonNode definition) {
		Workflow created = this.workflows.create(definition);
		return ResponseEntity.created(URI.create("/workflows/" + created.id())).body(WorkflowResponse.of(created));
	}

	@GetMapping
	List<WorkflowResponse> list() {
		return this.workflows.list().stream().map(WorkflowResponse::of).toList();
	}

	@GetMapping("/{id}")
	WorkflowResponse get(@PathVariable UUID id) {
		return WorkflowResponse.of(this.workflows.get(id));
	}

	@PutMapping("/{id}")
	WorkflowResponse replace(@PathVariable UUID id, @RequestBody JsonNode definition) {
		return WorkflowResponse.of(this.workflows.replace(id, definition));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable UUID id) {
		this.workflows.delete(id);
	}

	@ExceptionHandler
	ProblemDetail invalid(InvalidWorkflowException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The workflow is not valid");
		problem.setProperty("errors", ex.problems());
		return problem;
	}

	@ExceptionHandler
	ProblemDetail notFound(WorkflowNotFoundException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	record WorkflowResponse(UUID id, String name, JsonNode definition, Instant createdAt, Instant updatedAt) {

		static WorkflowResponse of(Workflow workflow) {
			return new WorkflowResponse(workflow.id(), workflow.name(), workflow.definition(), workflow.createdAt(),
					workflow.updatedAt());
		}

	}

}
