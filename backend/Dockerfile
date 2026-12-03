# One Dockerfile for every Java service: docker compose passes SERVICE (the Maven module).
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /app
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/
COPY workflow-service/pom.xml workflow-service/
COPY execution-service/pom.xml execution-service/
COPY mcp-gateway/pom.xml mcp-gateway/
RUN mvn -q -pl ${SERVICE} -am dependency:go-offline
COPY ${SERVICE}/src ${SERVICE}/src
# The workflow schema lives in schemas/ at the repo root; compose passes it as the "schemas" build context.
COPY --from=schemas workflow.schema.json /schemas/
RUN mvn -q -pl ${SERVICE} -am package -DskipTests

FROM eclipse-temurin:21-jre
ARG SERVICE
COPY --from=build /app/${SERVICE}/target/${SERVICE}-*.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
