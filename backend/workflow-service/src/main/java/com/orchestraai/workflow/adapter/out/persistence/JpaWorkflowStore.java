package com.orchestraai.workflow.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import tools.jackson.databind.json.JsonMapper;

import org.springframework.stereotype.Component;

import com.orchestraai.workflow.application.WorkflowStore;
import com.orchestraai.workflow.domain.Workflow;

/** WorkflowStore on PostgreSQL: the definition goes to a JSONB column. */
@Component
class JpaWorkflowStore implements WorkflowStore {

	private final WorkflowJpaRepository repository;

	private final JsonMapper json;

	JpaWorkflowStore(WorkflowJpaRepository repository, JsonMapper json) {
		this.repository = repository;
		this.json = json;
	}

	@Override
	public Workflow save(Workflow workflow) {
		this.repository.save(new WorkflowEntity(workflow.id(), workflow.name(), workflow.definition().toString(),
				workflow.createdAt(), workflow.updatedAt()));
		return workflow;
	}

	@Override
	public List<Workflow> findAll() {
		return this.repository.findAll().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<Workflow> findById(UUID id) {
		return this.repository.findById(id).map(this::toDomain);
	}

	@Override
	public void deleteById(UUID id) {
		this.repository.deleteById(id);
	}

	private Workflow toDomain(WorkflowEntity entity) {
		return new Workflow(entity.getId(), entity.getName(), this.json.readTree(entity.getDefinition()),
				entity.getCreatedAt(), entity.getUpdatedAt());
	}

}
