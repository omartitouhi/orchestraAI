package com.orchestraai.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Each path reaches the right service. The services are stubbed by a JDK HTTP server that answers with their name. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RoutingTests {

	private static final HttpServer workflowService = stub("workflow-service");

	private static final HttpServer executionService = stub("execution-service");

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	private int port;

	@DynamicPropertySource
	static void services(DynamicPropertyRegistry registry) {
		registry.add("WORKFLOW_SERVICE_URL", () -> url(workflowService));
		registry.add("EXECUTION_SERVICE_URL", () -> url(executionService));
	}

	@AfterAll
	static void stopStubs() {
		workflowService.stop(0);
		executionService.stop(0);
	}

	@Test
	void workflowsGoToWorkflowService() throws Exception {
		assertThat(send("GET", "/workflows").body()).isEqualTo("workflow-service GET /workflows");
		assertThat(send("GET", "/workflows/42").body()).isEqualTo("workflow-service GET /workflows/42");
	}

	@Test
	void helloAndRunsGoToExecutionService() throws Exception {
		assertThat(send("POST", "/hello").body()).isEqualTo("execution-service POST /hello");
		assertThat(send("GET", "/runs/7").body()).isEqualTo("execution-service GET /runs/7");
	}

	@Test
	void healthIsAnsweredByTheGatewayItself() throws Exception {
		assertThat(send("GET", "/health").body()).contains("api-gateway");
	}

	@Test
	void unknownPathIsNotForwarded() throws Exception {
		assertThat(send("GET", "/admin").statusCode()).isEqualTo(404);
	}

	private HttpResponse<String> send(String method, String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path))
			.method(method, HttpRequest.BodyPublishers.noBody())
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private static HttpServer stub(String name) {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			server.createContext("/", (exchange) -> {
				byte[] body = (name + " " + exchange.getRequestMethod() + " " + exchange.getRequestURI())
					.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			server.start();
			return server;
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static String url(HttpServer server) {
		return "http://localhost:" + server.getAddress().getPort();
	}

}
