package com.orchestraai.backend.workflow;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import tools.jackson.databind.JsonNode;

import org.springframework.stereotype.Component;

/** Checks a workflow against schemas/workflow.schema.json, copied into the jar at build time. */
@Component
class WorkflowSchemaValidator {

	private static final String SCHEMA = "/schemas/workflow.schema.json";

	private final Schema schema;

	WorkflowSchemaValidator() {
		try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream(SCHEMA), SCHEMA + " is missing")) {
			// English messages whatever the server locale: they are part of the API response.
			SchemaRegistryConfig config = SchemaRegistryConfig.builder().locale(Locale.ENGLISH).build();
			this.schema = SchemaRegistry
				.withDefaultDialect(SpecificationVersion.DRAFT_2020_12, (registry) -> registry.schemaRegistryConfig(config))
				.getSchema(in);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	/** Empty when the workflow is valid. Paths are JSON Pointers into the workflow, e.g. /nodes/2/params/provider. */
	List<Problem> validate(JsonNode workflow) {
		return this.schema.validate(workflow)
			.stream()
			.map((error) -> new Problem(error.getInstanceLocation().toString(), error.getMessage()))
			.toList();
	}

	record Problem(String path, String message) {
	}

}
