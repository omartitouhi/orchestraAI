package com.orchestraai.backend.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * One refused case per rule, on the triage example. Nodes: 0 start, 1 classify, 2 is_urgent (condition),
 * 3 open_ticket, 4 ticket_opened, 5 no_action, 6 logged. Edges: 0 start-classify, 1 classify-is_urgent,
 * 2 is_urgent-open_ticket (true), 3 open_ticket-ticket_opened, 4 is_urgent-no_action (false), 5 no_action-logged.
 */
class WorkflowGraphValidatorTests {

	private final WorkflowGraphValidator validator = new WorkflowGraphValidator();

	private final ObjectNode workflow = (ObjectNode) WorkflowSchemaValidatorTests
		.read(WorkflowSchemaValidatorTests.EXAMPLES.resolve("sensitive-ticket-triage.json"));

	private ArrayNode nodes() {
		return this.workflow.withArray("nodes");
	}

	private ArrayNode edges() {
		return this.workflow.withArray("edges");
	}

	private ObjectNode params(int node) {
		return (ObjectNode) nodes().get(node).get("params");
	}

	private void assertRefused(String path, String message) {
		assertThat(this.validator.validate(this.workflow)).contains(new WorkflowProblem(path, message));
	}

	@ParameterizedTest
	@MethodSource("com.orchestraai.backend.workflow.WorkflowSchemaValidatorTests#examples")
	void examplesAreValid(Path example) {
		assertThat(this.validator.validate(WorkflowSchemaValidatorTests.read(example))).isEmpty();
	}

	@Test
	void duplicateNodeId() {
		((ObjectNode) nodes().get(6)).put("id", "no_action");
		assertRefused("/nodes/6/id", "duplicate node id 'no_action'");
	}

	@Test
	void edgeToUnknownNode() {
		((ObjectNode) edges().get(5)).put("to", "ghost");
		assertRefused("/edges/5/to", "no node 'ghost'");
	}

	@Test
	void conditionEdgeWithoutPort() {
		((ObjectNode) edges().get(2)).remove("port");
		assertRefused("/edges/2", "an edge leaving condition 'is_urgent' needs a port");
	}

	@Test
	void portOnAnEdgeNotLeavingACondition() {
		((ObjectNode) edges().get(0)).put("port", "true");
		assertRefused("/edges/0/port", "only edges leaving a condition have a port");
	}

	@Test
	void cycle() {
		edges().addObject().put("from", "logged").put("to", "no_action");
		assertRefused("/edges/6", "this edge closes a cycle");
	}

	@Test
	void nodeNotReachableFromTheTrigger() {
		nodes().addObject().put("id", "orphan").put("type", "output").putObject("params").put("value", "x");
		assertRefused("/nodes/7", "node 'orphan' is not reachable from the trigger");
	}

	@Test
	void templateReadingANodeOnAnotherBranch() {
		params(4).put("value", "{{nodes.no_action.output}}");
		assertRefused("/nodes/4/params/value", "node 'no_action' is not upstream of 'ticket_opened'");
	}

	@Test
	void templateReadingItsOwnNode() {
		params(1).put("prompt", "Again: {{nodes.classify.output}}");
		assertRefused("/nodes/1/params/prompt", "node 'classify' is not upstream of 'classify'");
	}

	@Test
	void templateReadingAnUnknownNode() {
		params(5).put("template", "{{ nodes.ghost.output.text }}");
		assertRefused("/nodes/5/params/template", "no node 'ghost'");
	}

	@Test
	void templateNestedInToolArguments() {
		((ObjectNode) params(3).get("arguments")).put("title", "{{nodes.logged.output}}");
		assertRefused("/nodes/3/params/arguments/title", "node 'logged' is not upstream of 'open_ticket'");
	}

	@Test
	void outputSchemaIsNotReadAsATemplate() {
		((ObjectNode) params(1).get("outputSchema")).put("description", "{{nodes.ghost.output}}");
		assertThat(this.validator.validate(this.workflow)).isEmpty();
	}

}
