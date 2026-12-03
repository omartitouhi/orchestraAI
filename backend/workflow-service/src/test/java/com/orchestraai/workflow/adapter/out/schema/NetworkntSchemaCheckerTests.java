package com.orchestraai.workflow.adapter.out.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import tools.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.orchestraai.workflow.Examples;

class NetworkntSchemaCheckerTests {

	private final NetworkntSchemaChecker checker = new NetworkntSchemaChecker();

	@ParameterizedTest
	@MethodSource("com.orchestraai.workflow.Examples#all")
	void examplesAreValid(Path example) {
		assertThat(this.checker.check(Examples.read(example))).isEmpty();
	}

	@Test
	void unknownProviderIsReportedWithItsPath() {
		ObjectNode workflow = Examples.read("weekly-incidents-report.json");
		((ObjectNode) workflow.get("nodes").get(2).get("params")).put("provider", "not_a_provider");

		assertThat(this.checker.check(workflow))
			.anySatisfy((problem) -> assertThat(problem.path()).isEqualTo("/nodes/2/params/provider"));
	}

	@Test
	void secondTriggerIsRefused() {
		ObjectNode workflow = Examples.read("weekly-incidents-report.json");
		workflow.withArray("nodes")
			.addObject()
			.put("id", "start_2")
			.put("type", "trigger")
			.putObject("params")
			.put("kind", "manual");

		assertThat(this.checker.check(workflow)).isNotEmpty();
	}

	@Test
	void missingTriggerIsRefused() {
		ObjectNode workflow = Examples.read("weekly-incidents-report.json");
		workflow.withArray("nodes").remove(0);

		assertThat(this.checker.check(workflow)).isNotEmpty();
	}

}
