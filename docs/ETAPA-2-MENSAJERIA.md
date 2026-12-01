# Etapa 2 — primera integración RabbitMQ (2A)

Base: ZIP SOA de etapa 1, corrección Logback y dashboard v2 entregados en el chat. No incluye cambios locales no compartidos. Mantener `.env` y datos existentes. Añadir:

```env
RABBITMQ_USER=medicitas
RABBITMQ_PASSWORD=medicitas_rabbit_dev_cambiar
RABBITMQ_MANAGEMENT_PORT=15672
MESSAGING_SIMULATE_FAILURE=false
MESSAGING_RETRY_MINUTES=10
```

Cambiar contraseña de desarrollo. Arranque: `docker compose up -d --build --wait --wait-timeout 300`. Flyway aplica V2 sin borrar citas. RabbitMQ UI: http://localhost:15672. Grafana: http://localhost:3001, dashboard MediCitas | RabbitMQ y notificaciones. `docker compose restart prometheus grafana` si se reutilizan contenedores. No ejecutar `down -v`.

## Alcance
Core conserva la planificación, persistencia y consulta REST original; el nuevo worker ejecuta exclusivamente el envío mediante RabbitMQ, compartiendo JAR y BD. Los perfiles `broker-publisher` y `broker-consumer` separan responsabilidades. Sin broker se conserva el modo standalone existente. El trigger PostgreSQL crea una fila Outbox en la misma transacción de cada notificación pendiente, incluso para reintentos. Publicador periódico usa confirmaciones, mensajes persistentes, ruta obligatoria y bloqueo SQL. El consumidor confirma tras la transacción, bloquea la fila y comprueba intento/estado. Las notificaciones canceladas o ya procesadas se ignoran. El proveedor sigue siendo simulado. Fallos del proveedor reprograman el envío en BD (máximo original de 3 intentos); fallos técnicos del consumidor se reencolan con límite de entrega de la cola quorum y DLQ. No garantiza exactamente una entrega externa si el proveedor envía antes de fallar el commit; requerirá clave idempotente del proveedor real. La DLQ requiere revisión manual y replay controlado, no automatizado. Outbox no tiene política de purga aún. Contrato v1 es un comando interno de envío, no los eventos de dominio definitivos. El consumidor usa el formato canónico exacto generado por el publicador; no es un parser JSON general.

## Prueba local
1. `docker compose ps`, `docker compose logs --tail=100 api-service notification-service rabbitmq`.
2. `python scripts/smoke-soa.py` para regresión etapa 1.
3. Reservar una cita con paciente demo que acepte notificaciones. Consultar su endpoint existente GET `/api/v1/appointments/{id}/notifications`. Confirmación debe pasar a SENT, recordatorio queda PENDING hasta su fecha.
4. `docker compose stop notification-service`; reservar otra cita; verificar que reserva funciona, que la notificación queda PENDING y que la cola acumula mensajes. `docker compose start notification-service`; verificar entrega.
5. `docker compose stop rabbitmq`; reservar otra cita; verificar Outbox pendiente en SQL y API disponible. `docker compose start rabbitmq`; comprobar recuperación de mensajes.
6. Opcional: cambiar `MESSAGING_SIMULATE_FAILURE=true` y `MESSAGING_RETRY_MINUTES=1`, recrear notification-service, verificar intentos y FAILED; restaurar valores. Fallo de proveedor no equivale a DLQ técnica.
7. Consultar `SELECT id, notification_id, attempt, available_at, published_at FROM notification_outbox ORDER BY id DESC LIMIT 20;` en PostgreSQL y las colas desde la UI RabbitMQ.

Pendiente: compilación/ejecución real, pruebas automáticas de fallos, módulo Maven separado, contratos de eventos de dominio, propiedad de datos independiente, replay DLQ, pruebas de duplicados y orden concurrente, métricas por cola y alertas DLQ. No almacenar datos clínicos reales en este entorno.
