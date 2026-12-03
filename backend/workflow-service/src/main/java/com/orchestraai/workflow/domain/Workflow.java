package com.orchestraai.workflow.domain;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

/**
 * A stored workflow. The definition is the JSON document of schemas/workflow.schema.json, kept as JSON on purpose
 * (ADR-002): the schema is the contract, a parallel object model would be a second source of truth.
 */
public record Workflow(UUID id, String name, JsonNode definition, Instant createdAt, Instant updatedAt) {

	/** For a definition that already passed validation, so it has a name. */
	public static Workflow create(JsonNode definition, Instant now) {
		return new Workflow(UUID.randomUUID(), nameOf(definition), definition, now, now);
	}

	public Workflow replacedBy(JsonNode definition, Instant now) {
		return new Workflow(this.id, nameOf(definition), definition, this.createdAt, now);
	}

	private static String nameOf(JsonNode definition) {
		return definition.get("name").asString();
	}

}
