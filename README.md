# ORCHESTRA AI

AI-native workflow automation platform: workflows built by hand or from a prompt, combining several AI models and MCP tools, executed under the control of a rules engine.

## Structure

| Folder | Content |
| --- | --- |
| `frontend/` | React, TypeScript, Vite (React Flow comes in phase 1) |
| `backend/` | Java 21, Spring Boot microservices in clean architecture ([ADR-002](docs/adr/0002-microservices-clean-architecture.md)): `api-gateway`, `workflow-service`, `execution-service`, `mcp-gateway` |
| `ai-service/` | Python, FastAPI: request analysis, clarification, workflow generation |
| `schemas/` | `workflow.schema.json`, the contract shared by all services |
| `mcp-servers/` | Demo MCP servers |
| `evaluation/` | Test set, simulated user, comparator, analysis |
| `docs/` | Architecture decisions (`adr/`), project brief (`fiche/`) |

## Run everything

```bash
cp .env.example .env
docker compose up --build
```

- Frontend: http://localhost:5173
- API gateway: http://localhost:8080 (or the `BACKEND_PORT` set in `.env`); `/health`, `/workflows`, `/hello`
- Only the gateway is published. The Java services, PostgreSQL and the AI service stay on internal Docker networks; only `execution-service` reaches the AI service.
- The "Ask the model to say hello" button needs an [OpenRouter](https://openrouter.ai/keys) key in `OPENROUTER_API_KEY` (`.env`). For a local model instead, run [Ollama](https://ollama.com) on the host and set `LLM_MODEL=ollama/llama3.2`.

## Run a service on its own

```bash
cd backend && ./mvnw verify                                  # builds and tests the 4 Java services (Testcontainers needs Docker)
cd backend && ./mvnw -pl workflow-service spring-boot:run    # port 8081; needs your own PostgreSQL on localhost:5432
cd backend && ./mvnw -pl api-gateway spring-boot:run         # port 8080; execution-service 8082, mcp-gateway 8083
cd ai-service && uvicorn app.main:app --reload
cd frontend && npm install && npm run dev
```

## License

Licensed under the [Apache License 2.0](LICENSE).
