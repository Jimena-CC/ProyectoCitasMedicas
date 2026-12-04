FROM maven:3.9-eclipse-temurin-21 AS builder

# Reemplaza "mvn" por un wrapper que reintenta (con -U) solo si el fallo es de red (429, descarga fallida)
RUN <<'EOF'
set -e
REAL="$(command -v mvn)"
cat > /usr/local/bin/mvn <<SCRIPT
#!/bin/sh
U=""
for i in 1 2 3 4 5; do
  $REAL \$U "\$@" > /tmp/mvn.out 2>&1
  rc=\$?
  cat /tmp/mvn.out
  [ \$rc -eq 0 ] && exit 0
  grep -qE "status code: 429|Could not transfer|Connection reset|Read timed out" /tmp/mvn.out || exit \$rc
  echo "mvn falló por red (intento \$i), reintentando..."
  U="-U"
  sleep \$((i * 30))
done
exit 1
SCRIPT
chmod +x /usr/local/bin/mvn
EOF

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
