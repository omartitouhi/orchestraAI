package com.orchestraai.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import tools.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;

import com.orchestraai.workflow.Examples;
import com.orchestraai.workflow.domain.Workflow;
import com.orchestraai.workflow.domain.WorkflowProblem;

/** The use cases alone: an in-memory store and a fake schema checker, no Spring, no database. */
class WorkflowUseCasesTests {

	private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");

	private final Map<UUID, Workflow> saved = new LinkedHashMap<>();

	private final List<WorkflowProblem> schemaProblems = new ArrayList<>();

	private final WorkflowStore store = new WorkflowStore() {

		@Override
		public Workflow save(Workflow workflow) {
			WorkflowUseCasesTests.this.saved.put(workflow.id(), workflow);
			return workflow;
		}

		@Override
		public List<Workflow> findAll() {
			return List.copyOf(WorkflowUseCasesTests.this.saved.values());
		}

		@Override
		public Optional<Workflow> findById(UUID id) {
			return Optional.ofNullable(WorkflowUseCasesTests.this.saved.get(id));
		}

		@Override
		public void deleteById(UUID id) {
			WorkflowUseCasesTests.this.saved.remove(id);
		}

	};

	private final WorkflowUseCases useCases = new WorkflowUseCases(this.store, (workflow) -> this.schemaProblems,
			Clock.fixed(NOW, ZoneOffset.UTC));

	@Test
	void createStoresTheDefinitionWithItsName() {
		Workflow created = this.useCases.create(Examples.read("text-analysis-summary.json"));

		assertThat(created.name()).isEqualTo("Text analysis and summary");
		assertThat(created.createdAt()).isEqualTo(NOW);
		assertThat(this.saved).containsKey(created.id());
	}

	@Test
	void schemaProblemsStopTheSave() {
		this.schemaProblems.add(new WorkflowProblem("/schemaVersion", "must be the constant value '1'"));

		assertThatThrownBy(() -> this.useCases.create(Examples.read("text-analysis-summary.json")))
			.isInstanceOfSatisfying(InvalidWorkflowException.class,
					(ex) -> assertThat(ex.problems()).isEqualTo(this.schemaProblems));
		assertThat(this.saved).isEmpty();
	}

	@Test
	void graphRulesRunAfterTheSchema() {
		ObjectNode workflow = Examples.read("sensitive-ticket-triage.json");
		((ObjectNode) workflow.withArray("nodes").get(6)).put("id", "no_action");

		assertThatThrownBy(() -> this.useCases.create(workflow)).isInstanceOfSatisfying(InvalidWorkflowException.class,
				(ex) -> assertThat(ex.problems()).contains(new WorkflowProblem("/nodes/6/id", "duplicate node id 'no_action'")));
		assertThat(this.saved).isEmpty();
	}

	@Test
	void replaceKeepsIdAndCreationDate() {
		Workflow created = this.useCases.create(Examples.read("text-analysis-summary.json"));
		ObjectNode renamed = Examples.read("text-analysis-summary.json").put("name", "Renamed");

		Workflow replaced = this.useCases.replace(created.id(), renamed);

		assertThat(replaced.id()).isEqualTo(created.id());
		assertThat(replaced.name()).isEqualTo("Renamed");
		assertThat(replaced.createdAt()).isEqualTo(created.createdAt());
	}

	@Test
	void unknownIdIsNotFound() {
		UUID id = UUID.randomUUID();

		assertThatThrownBy(() -> this.useCases.get(id)).isInstanceOf(WorkflowNotFoundException.class);
		assertThatThrownBy(() -> this.useCases.delete(id)).isInstanceOf(WorkflowNotFoundException.class);
		assertThatThrownBy(() -> this.useCases.replace(id, Examples.read("text-analysis-summary.json")))
			.isInstanceOf(WorkflowNotFoundException.class);
	}

}
