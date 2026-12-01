# ==========================================
# ETAPA 1: BUILD
# ==========================================

FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .

RUN mvn -B dependency:go-offline

COPY src ./src

RUN mvn -B clean package -DskipTests


# ==========================================
# ETAPA 2: RUNTIME
# ==========================================

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache curl \
    && addgroup -S spring \
    && adduser -S -G spring spring

WORKDIR /app

# Preparar directorio opcional de logs
RUN mkdir -p /app/logs \
    && chown spring:spring /app/logs \
    && chmod 750 /app/logs

COPY --from=builder --chown=spring:spring \
    /app/target/medicitas-api.jar app.jar

USER spring:spring

EXPOSE 8080 8082

HEALTHCHECK --interval=15s \
    --timeout=5s \
    --start-period=60s \
    --retries=8 \
    CMD curl -fsS http://localhost:${MANAGEMENT_SERVER_PORT:-8080}/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]