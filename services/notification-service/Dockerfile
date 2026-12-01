FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
ARG OTEL_AGENT_VERSION=2.19.0
RUN mvn -B dependency:copy -Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:${OTEL_AGENT_VERSION} -DoutputDirectory=/otel -Dmdep.stripVersion=true
COPY src ./src
RUN mvn -B clean package -DskipTests
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl && addgroup -S spring && adduser -S -G spring spring
WORKDIR /app
RUN mkdir -p /app/logs && chown spring:spring /app/logs && chmod 750 /app/logs
COPY --from=builder --chown=spring:spring /app/target/notification-worker.jar app.jar
COPY --from=builder /otel/opentelemetry-javaagent.jar /app/opentelemetry-javaagent.jar
USER spring:spring
EXPOSE 8080 8082
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=8 CMD curl -fsS http://localhost:${MANAGEMENT_SERVER_PORT:-8082}/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
