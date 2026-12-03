package com.orchestraai.mcp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Will hold the MCP server registry and the tool calls (phase 2). Only execution-service may call it (ADR-002). */
@SpringBootApplication
public class McpGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(McpGatewayApplication.class, args);
	}

}
