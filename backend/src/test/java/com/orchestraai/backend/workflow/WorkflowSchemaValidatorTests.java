package com.orchestraai.backend.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class WorkflowSchemaValidatorTests {

	static final Path EXAMPLES = Path.of("..", "schemas", "examples");

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final WorkflowSchemaValidator validator = new WorkflowSchemaValidator();

	static Stream<Path> examples() throws IOException {
		return Files.list(EXAMPLES).filter((path) -> path.toString().endsWith(".json")).sorted();
	}

	static JsonNode read(Path path) {
		return JSON.readTree(path.toFile());
	}

	@ParameterizedTest
	@MethodSource("examples")
	void examplesAreValid(Path example) {
		assertThat(this.validator.validate(read(example))).isEmpty();
	}

	@Test
	void unknownProviderIsReportedWithItsPath() {
		ObjectNode workflow = (ObjectNode) read(EXAMPLES.resolve("weekly-incidents-report.json"));
		((ObjectNode) workflow.get("nodes").get(2).get("params")).put("provider", "not_a_provider");

		assertThat(this.validator.validate(workflow))
			.anySatisfy((problem) -> assertThat(problem.path()).isEqualTo("/nodes/2/params/provider"));
	}

	@Test
	void secondTriggerIsRefused() {
		ObjectNode workflow = (ObjectNode) read(EXAMPLES.resolve("weekly-incidents-report.json"));
		workflow.withArray("nodes").addObject().put("id", "start_2").put("type", "trigger").putObject("params")
			.put("kind", "manual");

		assertThat(this.validator.validate(workflow)).isNotEmpty();
	}

	@Test
	void missingTriggerIsRefused() {
		ObjectNode workflow = (ObjectNode) read(EXAMPLES.resolve("weekly-incidents-report.json"));
		workflow.withArray("nodes").remove(0);

		assertThat(this.validator.validate(workflow)).isNotEmpty();
	}

}
