package com.orchestraai.workflow.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of the workflows table. Mapped to and from the domain Workflow by JpaWorkflowStore. */
@Entity
@Table(name = "workflows")
class WorkflowEntity {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String name;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private String definition;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected WorkflowEntity() {
	}

	WorkflowEntity(UUID id, String name, String definition, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.name = name;
		this.definition = definition;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	UUID getId() {
		return this.id;
	}

	String getName() {
		return this.name;
	}

	String getDefinition() {
		return this.definition;
	}

	Instant getCreatedAt() {
		return this.createdAt;
	}

	Instant getUpdatedAt() {
		return this.updatedAt;
	}

}
