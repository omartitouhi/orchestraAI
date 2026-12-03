package com.orchestraai.backend.workflow;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workflows")
class Workflow {

	@Id
	@GeneratedValue
	private UUID id;

	/** Copy of definition.name, so lists don't need to read the JSON. */
	@Column(nullable = false)
	private String name;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private String definition;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	protected Workflow() {
	}

	Workflow(String name, String definition) {
		this.name = name;
		this.definition = definition;
	}

	void update(String name, String definition) {
		this.name = name;
		this.definition = definition;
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
