package com.orchestraai.workflow.adapter.out.schema;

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

import com.orchestraai.workflow.application.SchemaChecker;
import com.orchestraai.workflow.domain.WorkflowProblem;

/** SchemaChecker with networknt json-schema-validator; the schema is copied into the jar at build time. */
@Component
class NetworkntSchemaChecker implements SchemaChecker {

	private static final String SCHEMA = "/schemas/workflow.schema.json";

	private final Schema schema;

	NetworkntSchemaChecker() {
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

	@Override
	public List<WorkflowProblem> check(JsonNode workflow) {
		return this.schema.validate(workflow)
			.stream()
			.map((error) -> new WorkflowProblem(error.getInstanceLocation().toString(), error.getMessage()))
			.toList();
	}

}
