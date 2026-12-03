package com.orchestraai.backend.workflow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;

import org.springframework.stereotype.Component;

/**
 * The graph rules JSON Schema cannot express (schemas/README.md). Runs only on workflows that already match the
 * schema, so required fields are there. The single trigger is a schema rule (minContains / maxContains).
 */
@Component
class WorkflowGraphValidator {

	private static final Pattern REFERENCE = Pattern.compile("\\{\\{\\s*nodes\\.([a-z][a-z0-9_]*)\\.output\\b");

	/** Params holding a JSON Schema, not templates. */
	private static final Set<String> SCHEMA_PARAMS = Set.of("inputSchema", "outputSchema");

	/** Empty when the graph is valid. */
	List<WorkflowProblem> validate(JsonNode workflow) {
		JsonNode nodes = workflow.get("nodes");
		JsonNode edges = workflow.get("edges");
		List<WorkflowProblem> problems = new ArrayList<>();

		Map<String, Integer> index = new HashMap<>();
		for (int i = 0; i < nodes.size(); i++) {
			String id = nodes.get(i).get("id").asString();
			if (index.putIfAbsent(id, i) != null) {
				problems.add(new WorkflowProblem("/nodes/" + i + "/id", "duplicate node id '" + id + "'"));
			}
		}

		for (int e = 0; e < edges.size(); e++) {
			JsonNode edge = edges.get(e);
			for (String end : List.of("from", "to")) {
				String id = edge.get(end).asString();
				if (!index.containsKey(id)) {
					problems.add(new WorkflowProblem("/edges/" + e + "/" + end, "no node '" + id + "'"));
				}
			}
			Integer from = index.get(edge.get("from").asString());
			if (from != null) {
				boolean fromCondition = "condition".equals(nodes.get(from).get("type").asString());
				if (fromCondition && !edge.has("port")) {
					problems.add(new WorkflowProblem("/edges/" + e,
							"an edge leaving condition '" + edge.get("from").asString() + "' needs a port"));
				}
				if (!fromCondition && edge.has("port")) {
					problems.add(new WorkflowProblem("/edges/" + e + "/port", "only edges leaving a condition have a port"));
				}
			}
		}
		if (!problems.isEmpty()) {
			return problems; // the rules below need unique ids and edges between existing nodes
		}

		int n = nodes.size();
		int[] target = new int[edges.size()];
		List<List<Integer>> out = new ArrayList<>();
		List<List<Integer>> in = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			out.add(new ArrayList<>());
			in.add(new ArrayList<>());
		}
		for (int e = 0; e < edges.size(); e++) {
			int from = index.get(edges.get(e).get("from").asString());
			target[e] = index.get(edges.get(e).get("to").asString());
			out.get(from).add(e);
			in.get(target[e]).add(from);
		}

		boolean acyclic = checkNoCycle(out, target, problems);
		checkReachable(nodes, out, target, problems);
		if (acyclic) {
			checkTemplates(nodes, index, in, problems);
		}
		return problems;
	}

	/** Iterative depth-first search: an edge to a node still on the stack closes a cycle. */
	private boolean checkNoCycle(List<List<Integer>> out, int[] target, List<WorkflowProblem> problems) {
		int[] state = new int[out.size()]; // 0 not seen, 1 on the stack, 2 done
		int before = problems.size();
		for (int start = 0; start < out.size(); start++) {
			if (state[start] != 0) {
				continue;
			}
			ArrayDeque<int[]> stack = new ArrayDeque<>();
			stack.push(new int[] { start, 0 });
			state[start] = 1;
			while (!stack.isEmpty()) {
				int[] top = stack.peek();
				List<Integer> edges = out.get(top[0]);
				if (top[1] == edges.size()) {
					state[top[0]] = 2;
					stack.pop();
					continue;
				}
				int e = edges.get(top[1]++);
				int to = target[e];
				if (state[to] == 1) {
					problems.add(new WorkflowProblem("/edges/" + e, "this edge closes a cycle"));
				}
				else if (state[to] == 0) {
					state[to] = 1;
					stack.push(new int[] { to, 0 });
				}
			}
		}
		return problems.size() == before;
	}

	private void checkReachable(JsonNode nodes, List<List<Integer>> out, int[] target, List<WorkflowProblem> problems) {
		int trigger = 0;
		while (!"trigger".equals(nodes.get(trigger).get("type").asString())) {
			trigger++;
		}
		boolean[] seen = new boolean[nodes.size()];
		ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(trigger));
		seen[trigger] = true;
		while (!queue.isEmpty()) {
			for (int e : out.get(queue.poll())) {
				if (!seen[target[e]]) {
					seen[target[e]] = true;
					queue.add(target[e]);
				}
			}
		}
		for (int i = 0; i < nodes.size(); i++) {
			if (!seen[i]) {
				problems.add(new WorkflowProblem("/nodes/" + i,
						"node '" + nodes.get(i).get("id").asString() + "' is not reachable from the trigger"));
			}
		}
	}

	/** {{nodes.x.output}} may only name a node upstream of the one using it. */
	private void checkTemplates(JsonNode nodes, Map<String, Integer> index, List<List<Integer>> in,
			List<WorkflowProblem> problems) {
		for (int i = 0; i < nodes.size(); i++) {
			int node = i;
			String id = nodes.get(i).get("id").asString();
			Set<Integer> upstream = new HashSet<>();
			ArrayDeque<Integer> queue = new ArrayDeque<>(in.get(node));
			while (!queue.isEmpty()) {
				int previous = queue.poll();
				if (upstream.add(previous)) {
					queue.addAll(in.get(previous));
				}
			}
			BiConsumer<String, String> check = (pointer, referenced) -> {
				Integer ref = index.get(referenced);
				if (ref == null) {
					problems.add(new WorkflowProblem(pointer, "no node '" + referenced + "'"));
				}
				else if (!upstream.contains(ref)) {
					problems.add(new WorkflowProblem(pointer, "node '" + referenced + "' is not upstream of '" + id + "'"));
				}
			};
			for (Map.Entry<String, JsonNode> param : nodes.get(i).get("params").properties()) {
				if (!SCHEMA_PARAMS.contains(param.getKey())) {
					findReferences(param.getValue(), "/nodes/" + i + "/params/" + escape(param.getKey()), check);
				}
			}
		}
	}

	private void findReferences(JsonNode value, String pointer, BiConsumer<String, String> found) {
		if (value.isString()) {
			Matcher matcher = REFERENCE.matcher(value.asString());
			while (matcher.find()) {
				found.accept(pointer, matcher.group(1));
			}
		}
		else if (value.isArray()) {
			for (int i = 0; i < value.size(); i++) {
				findReferences(value.get(i), pointer + "/" + i, found);
			}
		}
		else if (value.isObject()) {
			for (Map.Entry<String, JsonNode> field : value.properties()) {
				findReferences(field.getValue(), pointer + "/" + escape(field.getKey()), found);
			}
		}
	}

	private static String escape(String key) {
		return key.replace("~", "~0").replace("/", "~1");
	}

}
