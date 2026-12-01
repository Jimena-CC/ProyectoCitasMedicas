# Etapa 4 — Autonomía de persistencia, contratos y trazabilidad

## Alcance

Se parte de la entrega 2B–3. La API REST pública conserva `/api/v1`; no se cambian Web ni JavaFX. Core, Reporting y Notification tienen artefactos Maven, Dockerfiles, procesos y volúmenes PostgreSQL propios. En Compose:

| Servicio | Almacenamiento propio | Responsabilidad |
|---|---|---|
| Core (`medicitas-api.jar`) | `postgres_data` | Citas, pacientes, seguridad, programación de notificaciones, estado visible al cliente y dos outboxes |
| Reporting (`medicitas-reporting.jar`) | `reporting_data` | Instantáneas reducidas de hechos y diario idempotente de eventos de citas |
| Notification (`notification-worker.jar`) | `notification_data` | Recibos idempotentes de intentos de despacho y ejecución simulada |

Las redes de datos son distintas. No se proporcionan credenciales de Core a Reporting ni Notification. Los tres servicios de negocio siguen compartiendo infraestructura RabbitMQ y observabilidad en desarrollo. Reporting ya no recibe la clave de firma JWT: delega la autorización vigente en Core. Core conserva las entidades de programación y la vista del estado de notificación para mantener la transacción y la API pública existente. El worker conserva únicamente recibos; **no se han transferido a su base todos los datos de programación o el historial anterior**.

## Contratos

- `contracts/events/v1/notification-dispatch.json`: se mantiene el contrato anterior. Su cuerpo no depende del orden JSON. El encabezado AMQP `traceparent` se añade sin cambiar v1.
- `contracts/events/v1/appointment-event.json`: evento de creación, reprogramación, anulación y resultado de asistencia. Se genera mediante trigger transaccional sobre `appointment_history`, sin motivo de consulta, identificación del paciente, teléfono o correo. El publicador recupera eventos pendientes y espera confirmación RabbitMQ; Reporting registra el evento una sola vez mediante clave primaria. Los eventos nuevos se producen después de V4; no se reenvía el historial antiguo automáticamente.
- `contracts/internal/notification-outcome-v1.json`: `POST /internal/v1/notifications/outcome`, protegido por `X-Internal-Token`. El worker envía el identificador y resultado simulado; Core revalida la programación, persiste un resultado por evento y devuelve `sent`, `retry`, `failed`, `cancelled` o `ignored`. El recibo del worker se confirma antes de ACK. Si la respuesta HTTP se pierde tras el commit, el resultado guardado permite repetir la operación sin incrementar el intento otra vez.
- `contracts/internal/reporting-snapshot-v1.json`: `GET /internal/v1/reporting/snapshot?from=YYYY-MM-DD&to=YYYY-MM-DD`. Se revalida el JWT y el rol ADMIN en Core, sin copiar usuarios ni claves. La proyección local almacena solo especialidad, sede y estado de cada hecho. Los cálculos/CSV/XLSX reproducen los originales. Se captura una instantánea nueva por solicitud, en una lectura consistente, y se elimina después de una hora. No se sirve información antigua ante una caída de Core. El diario AMQP es una proyección de eventos; no sustituye a esta consulta de hechos actuales, ya que los cambios de catálogos y cupos también influyen en los reportes.

Nginx rechaza `/internal/`. Estos contratos no se exponen al navegador. El token interno no debe reutilizar el secreto JWT. El transporte interno sigue siendo HTTP en redes locales; mTLS, secretos gestionados, credenciales RabbitMQ por servicio y permisos mínimos de exporters quedan para la etapa 6.

## Trazabilidad

V3 y V4 conservan el `traceparent` de la operación al crear las notificaciones y el historial de citas. Se extrae al publicar, se envía por encabezados AMQP, y los consumidores crean spans relacionados. El worker propaga contexto hacia Core por HTTP. Los eventos previos a la migración no tienen contexto; un recordatorio muy posterior puede superar la retención de Tempo (48 horas). El muestreo debe estar en 1.0 para la prueba local. Verificar en Tempo que los spans de Core, Outbox, Reporting y Notification comparten Trace ID para una reserva nueva; la instrumentación automática también puede crear spans adicionales.

## Actualización (Windows / PowerShell)

1. Copiar los archivos de esta versión conservando `.env`, `.git` y cambios locales; realizar backup de la base actual.
2. Añadir a `.env` tres valores diferentes y seguros (ejemplos de desarrollo en `.env.example`): `NOTIFICATION_DB_PASSWORD`, `REPORTING_DB_PASSWORD`, `INTERNAL_NOTIFICATION_TOKEN` (mínimo 32 caracteres). No cambiar credenciales de volúmenes existentes.
3. Detener los tres procesos Java: `docker compose stop api-service reporting-service notification-service`.
4. `docker compose config --quiet`
5. `docker compose up -d --build --wait --wait-timeout 300`
6. `docker compose restart prometheus grafana` y `docker compose ps`.
7. `python scripts/smoke-soa.py` (valida autenticación, reportes, CSV/XLSX, gateway y métricas de las tres bases).

Flyway ejecuta V3 y V4 sobre la base existente; las otras dos bases se crean con migraciones propias. No ejecutar `down -v` ni borrar solo la base Core conservando los recibos/eventos de las otras bases: sus identificadores pertenecen al mismo conjunto de datos. Si se requiere reinicializar, realizar una operación coordinada con backup. Para volver a la entrega anterior, restaurar el conjunto completo de backup y la versión de código compatible con sus migraciones; no eliminar a mano el historial de Flyway.

## Verificación funcional manual

- Reservar, cancelar y reprogramar una cita desde Web o Desktop; verificar las respuestas HTTP y el estado de notificación.
- Como administrador, comparar reportes JSON/CSV/XLSX con los datos previos. Detener Reporting y comprobar que Core sigue atendiendo citas; reactivarlo y consultar reportes.
- Detener Notification y crear una reserva, volver a iniciarlo y confirmar el estado. Detener RabbitMQ y verificar la recuperación de ambos outboxes.
- Consultar RabbitMQ Management: `medicitas.notifications.queue`, `medicitas.reporting.appointments.queue` y sus DLQ. Los nuevos paneles de Grafana muestran profundidad por cola, eventos publicados y registrados, llamadas internas, y salud de las tres bases.
- Consultar `dispatch_receipt` y `appointment_event` en las respectivas bases para confirmar los recibos y el diario; no se almacenan cuerpos de notificaciones.
- En Grafana Explore / Tempo buscar `{ resource.service.name = "medicitas-core" }`; abrir una traza de reserva reciente y localizar los spans `notification.outbox.publish`, `notification.dispatch`, `appointment.event.publish`, `appointment.event.record`.

## Reenvío controlado de DLQ

Primero solucionar la causa del fallo y revisar el tipo de mensaje desde RabbitMQ Management (no reenviar mensajes inválidos). Consultar profundidad sin modificar la cola:

```powershell
docker compose run --rm --no-deps notification-service --spring.profiles.active=broker,dlq-replay --spring.main.web-application-type=none --dlq.replay.kind=notification
```

Reenviar hasta 20 mensajes, con confirmación explícita:

```powershell
docker compose run --rm --no-deps notification-service --spring.profiles.active=broker,dlq-replay --spring.main.web-application-type=none --dlq.replay.kind=notification --dlq.replay.limit=20 --dlq.replay.confirm=true
```

Para eventos de citas, usar `--dlq.replay.kind=reporting`. Se conserva el ID original y el encabezado `traceparent`, y se confirma la publicación antes de ACK en DLQ. No se ejecuta en el worker normal. Si falla después de publicar y antes de ACK, puede haber duplicados; ambos consumidores implementan idempotencia. Una notificación ya marcada FAILED por el proveedor simulado es un fallo de negocio, no se recupera automáticamente por DLQ.

## Límites y próximos trabajos

- Solo proveedor simulado, sin envío real ni garantía exactly-once de proveedor externo. La composición/entrega real de correo y SMS queda fuera de esta versión; no se comparte PII con el broker.
- El Reporting independiente utiliza un contrato síncrono para obtener hechos actuales, no una proyección completamente autónoma en tiempo real. Si Core no responde, devuelve error 503 y no concede acceso usando credenciales desactualizadas. Su persistencia local y su diario son independientes.
- Core conserva la programación y estado visible de notificaciones; los recibos de despacho son propios de Notification. Los servicios ya no leen directamente bases ajenas.
- Los eventos tienen entrega al menos una vez; la idempotencia está en base de datos. El journal se conserva para auditoría de desarrollo; las políticas completas de retención, seguridad y backup quedan para etapa 6.
- Las colas usan `basicGet` y reintentos limitados; backoff, circuit breaker, carga, métricas de contenedores y pruebas de fallos extensivas corresponden a la etapa 5. Los secretos y usuarios de prueba de `.env.example` solo son para desarrollo.
- Se validó sintaxis estática; no se ejecutaron compilación Maven ni contenedores en este entorno. Ejecutar las pruebas antes de dar por cerrada la etapa.

Referencia técnica de métricas detalladas RabbitMQ: https://www.rabbitmq.com/docs/4.1/prometheus. Jackson 3: https://docs.spring.io/spring-boot/reference/features/json.html.
