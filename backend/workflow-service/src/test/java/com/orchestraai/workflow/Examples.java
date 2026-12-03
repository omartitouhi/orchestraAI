package com.orchestraai.workflow;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** The example workflows of schemas/examples, read from the repo (tests run in backend/workflow-service). */
public final class Examples {

	public static final Path DIR = Path.of("..", "..", "schemas", "examples");

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private Examples() {
	}

	public static List<Path> all() throws IOException {
		try (var files = Files.list(DIR)) {
			return files.filter((path) -> path.toString().endsWith(".json")).sorted().toList();
		}
	}

	public static ObjectNode read(Path path) {
		return (ObjectNode) JSON.readTree(path.toFile());
	}

	public static ObjectNode read(String name) {
		return read(DIR.resolve(name));
	}

	public static String text(String name) throws IOException {
		return Files.readString(DIR.resolve(name));
	}

}
