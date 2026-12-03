package com.orchestraai.backend.workflow;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Full stack: HTTP, schema validation, Flyway migration and JSONB on a real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class WorkflowApiTests {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

	@Autowired
	private MockMvc mvc;

	static Iterable<Path> examples() throws Exception {
		return WorkflowSchemaValidatorTests.examples().toList();
	}

	@ParameterizedTest
	@MethodSource("examples")
	void examplesAreAccepted(Path example) throws Exception {
		this.mvc.perform(post("/workflows").contentType(MediaType.APPLICATION_JSON).content(Files.readString(example)))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.definition.schemaVersion").value("1"));
	}

	@Test
	void createReadUpdateDelete() throws Exception {
		String body = Files.readString(WorkflowSchemaValidatorTests.EXAMPLES.resolve("text-analysis-summary.json"));
		String created = this.mvc
			.perform(post("/workflows").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String id = JsonPath.read(created, "$.id");
		String name = JsonPath.read(created, "$.name");

		this.mvc.perform(get("/workflows/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value(name));
		this.mvc.perform(get("/workflows")).andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem(id)));

		String renamed = body.replace("\"name\": \"" + name + "\"", "\"name\": \"Renamed\"");
		this.mvc.perform(put("/workflows/" + id).contentType(MediaType.APPLICATION_JSON).content(renamed))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Renamed"))
			.andExpect(jsonPath("$.definition.name").value("Renamed"));

		this.mvc.perform(delete("/workflows/" + id)).andExpect(status().isNoContent());
		this.mvc.perform(get("/workflows/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void invalidWorkflowIsRefusedWithReadableErrors() throws Exception {
		String body = Files.readString(WorkflowSchemaValidatorTests.EXAMPLES.resolve("weekly-incidents-report.json"))
			.replace("\"schemaVersion\": \"1\"", "\"schemaVersion\": \"2\"");

		this.mvc.perform(post("/workflows").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[*].path", hasItem("/schemaVersion")))
			.andExpect(jsonPath("$.errors[0].message").value("must be the constant value '1'"));
	}

	@Test
	void graphErrorIsRefusedAfterTheSchemaCheck() throws Exception {
		String body = Files.readString(WorkflowSchemaValidatorTests.EXAMPLES.resolve("sensitive-ticket-triage.json"))
			.replace("\"id\": \"logged\"", "\"id\": \"no_action\"");

		this.mvc.perform(post("/workflows").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[*].path", hasItem("/nodes/6/id")));
	}

	@Test
	void invalidUpdateIsRefused() throws Exception {
		String body = Files.readString(WorkflowSchemaValidatorTests.EXAMPLES.resolve("sensitive-ticket-triage.json"));
		String id = JsonPath.read(this.mvc
			.perform(post("/workflows").contentType(MediaType.APPLICATION_JSON).content(body))
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.id");

		this.mvc.perform(put("/workflows/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"x\"}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void unknownWorkflowIsNotFound() throws Exception {
		this.mvc.perform(get("/workflows/00000000-0000-0000-0000-000000000000")).andExpect(status().isNotFound());
		this.mvc.perform(delete("/workflows/00000000-0000-0000-0000-000000000000")).andExpect(status().isNotFound());
	}

}
