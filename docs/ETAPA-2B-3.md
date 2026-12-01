# Etapas 2B (artefacto independiente) y 3 (trazas iniciales)

## Alcance
El worker usa su propio Maven, JAR y Dockerfile en `services/notification-service`. Conserva el contrato `notification.dispatch.v1`, las colas y la migración V2; no requiere JWT ni carga controladores de negocio. La persistencia sigue compartida de forma transitoria: consulta el estado de cita y actualiza la notificación mediante JDBC dentro de una transacción con bloqueo de fila. El trigger V2 programa los reintentos. El proveedor sigue siendo simulado: no envía correos/SMS reales ni compone su contenido. La creación, cancelación y consulta de notificaciones siguen en Core. No se garantiza exactamente una vez para un proveedor externo.

No se ha separado la propiedad de datos ni se han introducido eventos de dominio nuevos. El worker anterior queda en el código de la API para compatibilidad, pero no se activa su perfil consumidor en Compose. No activar dos consumidores de versiones diferentes intencionadamente durante la migración.

## Arranque (PowerShell)
Conservar `.env` y volúmenes de 2A. No ejecutar `down -v`.

```powershell
docker compose stop notification-service
docker compose config --quiet
docker compose build api-service notification-service
docker compose up -d --wait --wait-timeout 300
docker compose restart prometheus grafana
docker compose ps
```
El primer build necesita acceso a Maven Central para el agente Java. Los servicios Java usan más memoria que en 2A; asignar suficiente RAM a Docker Desktop (por ejemplo 8 GB si está disponible). Para desactivar instrumentación temporalmente, usar `OTEL_JAVA_TOOL_OPTIONS=-Dotel.sdk.disabled=true` en `.env` y recrear los tres servicios Java.

## Trazas
Grafana > Explore > Tempo > Search: seleccionar `medicitas-core`, `medicitas-reporting` o `medicitas-notification`; generar tráfico primero. Los agentes envían OTLP HTTP directamente a Tempo (puerto interno 4318); Prometheus conserva las métricas y Loki los logs. En Explore > Loki, los registros con trace_id no vacío permiten abrir la traza. Retención de trazas 48 horas. El muestreo predeterminado es 100% para desarrollo y se puede cambiar con OTEL_SAMPLE_RATE (0 a 1).

Las trazas de la petición HTTP original y del publicador Outbox **no comparten necesariamente un trace ID**, ya que el contexto no se persiste en V2. La propagación del cliente RabbitMQ y basicGet debe verificarse en ejecución. No se instrumenta Nginx con un módulo OpenTelemetry; conserva X-Request-ID. No se capturan deliberadamente cuerpos, tokens ni parámetros SQL; usar exclusivamente datos ficticios, ya que URLs y atributos de instrumentación pueden contener identificadores. Tempo usa root en este Compose local para evitar permisos del volumen; endurecer antes de producción.

## Validación local
- `docker compose logs --tail=100 notification-service tempo` y revisar que no haya errores de conexión/exportación.
- `docker compose exec notification-service curl -fsS http://localhost:8082/actuator/health/readiness` debe indicar UP.
- `python scripts/smoke-soa.py` valida contratos HTTP existentes.
- Reservar cita con notificaciones, verificar SENT en cliente. Detener worker, reservar, iniciarlo y verificar recuperación. Repetir con broker detenido y posteriormente iniciado. Simular fallo con MESSAGING_SIMULATE_FAILURE=true y MESSAGING_RETRY_MINUTES=1; comprobar FAILED después del máximo, restaurar configuración.
- Prometheus Targets: spring/notification y tempo UP. Grafana: generar solicitudes y verificar trazas, logs y dashboards existentes.

## Siguiente etapa
Separar tablas, credenciales y propiedad de notificaciones, migrar contratos y consulta de estado, persistir contexto de trazas en Outbox, añadir pruebas de integración reales y luego resiliencia y carga. No se ha ejecutado Docker ni Maven en el entorno de edición.
