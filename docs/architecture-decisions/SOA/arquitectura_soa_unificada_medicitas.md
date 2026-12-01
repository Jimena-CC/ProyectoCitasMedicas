# Arquitectura Orientada a Servicios (SOA) — MediCitas

Documento técnico unificado de arquitectura, evolución por etapas, operación, observabilidad, resiliencia y seguridad del ecosistema **MediCitas**.

---

## 1. Justificación Estratégica y Técnica de la Implementación SOA

La transición de una arquitectura monolítica hacia una **Arquitectura Orientada a Servicios (SOA)** en **MediCitas** responde a la necesidad de construir un sistema médico modular, auditable, tolerante a fallos y preparado para escalar de forma controlada sin comprometer la continuidad operativa de la atención clínica.

### ¿Por qué implementar SOA en este proyecto?

1. **Observabilidad y Monitoreo Granular de Extremo a Extremo**
   - Al desacoplar responsabilidades en servicios bien definidos (_Core_, _Reporting_ y _Notification_), cada componente expone sus propias métricas de negocio e infraestructura (JVM, HikariCP, latencia HTTP p95, profundidad de colas, tasas de error).
   - Mediante **Prometheus, Grafana, Loki, Tempo y OpenTelemetry**, es posible aislar exactamente qué servicio consume más recursos, dónde se produce un cuello de botella o qué flujo falló, utilizando correlación distribuida (`traceparent` y `X-Request-ID`) desde el API Gateway hasta las bases de datos y el broker de mensajes.
2. **Aislamiento de Fallos y Alta Disponibilidad Operativa (Fault Isolation)**
   - En un monolito tradicional, una consulta pesada de reportes estadísticos o una caída en el proveedor de correos/SMS puede saturar el pool de conexiones o bloquear hilos críticos de atención.
   - Con SOA, si el **Reporting Service** o el **Notification Service** sufren degradación o mantenimiento, el **Core Service** continúa agendando, reprogramando y atendiendo citas con normalidad. Los patrones **Circuit Breaker** (Resilience4j) y **Transactional Outbox** garantizan que los fallos sean contenidos y recuperables automáticamente.
3. **Desacoplamiento de Persistencia y Propiedad de Datos**
   - Cada servicio administra su propio esquema y volumen PostgreSQL (`postgres_data`, `reporting_data`, `notification_data`), eliminando el acoplamiento a nivel de base de datos, evitando bloqueos cruzados de tablas y permitiendo políticas de respaldo, retención y seguridad diferenciadas por dominio.
4. **Procesamiento Asíncrono y Escalabilidad Independiente**
   - Las tareas no inmediatas (confirmaciones, recordatorios, proyecciones de eventos) se delegan a **RabbitMQ** con garantías de entrega _at-least-once_, reintentos controlados, idempotencia y **Dead Letter Queues (DLQ)**. Esto permite escalar trabajadores de fondo según la demanda sin sobredimensionar el núcleo transaccional.
5. **Contratos Explícitos, Reutilización y Seguridad por Capas**
   - La exposición de interfaces estandarizadas (API REST pública versionada `/api/v1` tras un único **API Gateway Nginx**, contratos internos protegidos por tokens y eventos JSON versionados) permite que múltiples clientes (Aplicación Web SPA y Kiosco JavaFX) consuman el sistema de forma uniforme mientras se aplican controles estrictos de acceso (RBAC, redes aisladas y principio de mínimo privilegio).

---

## 2. Arquitectura General del Sistema

La plataforma separa claramente los planos de **Presentación/Gateway**, **Servicios de Negocio**, **Mensajería**, **Persistencia Autónoma** y **Observabilidad**.

### Componentes de Negocio e Infraestructura

| Componente               | Artefacto / Tecnología                                | Almacenamiento / Red             | Responsabilidad Principal                                                                                                           |
| :----------------------- | :---------------------------------------------------- | :------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------- |
| **API Gateway**          | Nginx (`localhost:3000` / TLS `3443`)                 | Red pública / interna            | Punto único de entrada, servidor estático SPA, enrutamiento `/api/v1`, bloqueo de rutas `/internal/` e inyección de `X-Request-ID`. |
| **Core Service**         | `medicitas-api.jar` (Spring Boot)                     | PostgreSQL (`postgres_data`)     | Autenticación JWT, pacientes, médicos, disponibilidad, citas, admisión, catálogos, auditoría y publicación de eventos Outbox.       |
| **Reporting Service**    | `medicitas-reporting.jar` (Spring Boot)               | PostgreSQL (`reporting_data`)    | Reportes estadísticos, ocupación, inasistencias, exportación CSV/XLSX, diario de eventos y consultas resilientes con Resilience4j.  |
| **Notification Service** | `notification-worker.jar` (Spring Boot)               | PostgreSQL (`notification_data`) | Worker independiente para despacho asíncrono de notificaciones, control de idempotencia y recibos de ejecución.                     |
| **Message Broker**       | RabbitMQ (`15672`)                                    | Volumen persistente              | Topic Exchange `medicitas.events`, colas principales y Dead Letter Queues (`medicitas.dead`) con confirmación de publicación.       |
| **Observabilidad**       | Prometheus, Grafana, Loki, Tempo, Alloy, Alertmanager | Volúmenes de métricas/logs       | Métricas en tiempo real, dashboards aprovisionados, logs centralizados, trazabilidad distribuida OTLP y alertas automatizadas.      |

---

## 3. Evolución Consolidada por Etapas

El desarrollo de la arquitectura SOA se ejecutó de manera incremental en 6 etapas:

- **Etapa 1 — Fundación SOA y Observabilidad:** Separación inicial de despliegue entre _Core_ y _Reporting_, centralización detrás de Nginx (`:3000`), redirección del cliente JavaFX al Gateway, correlación `X-Request-ID`, stack Prometheus/Grafana/Loki/Alloy/Alertmanager y pruebas smoke iniciales.
- **Etapa 2 (2A y 2B) — Mensajería Asíncrona y Worker Independiente:** Incorporación de RabbitMQ, patrón **Transactional Outbox** (`V2__notification_outbox.sql`), contrato `notification.dispatch.v1`, separación de `notification-service` en su propio proyecto Maven y manejo de reintentos y DLQ.
- **Etapa 3 — Trazabilidad Distribuida:** Instrumentación con **OpenTelemetry** y exportación OTLP HTTP hacia **Grafana Tempo** (`medicitas-core`, `medicitas-reporting`, `medicitas-notification`), propagando `traceparent` entre HTTP, Outbox y encabezados AMQP.
- **Etapa 4 — Autonomía de Persistencia y Contratos:** Independencia completa de proyectos Maven y bases de datos PostgreSQL para los tres servicios, eliminación de lecturas cruzadas de BD, contratos internos protegidos (`X-Internal-Token`), eventos de dominio (`appointment-event.json`), idempotencia en consumidores y herramienta CLI para replay controlado de DLQ.
- **Etapa 5 — Resiliencia y Rendimiento:** Configuración de **Resilience4j** (Circuit Breaker y timeouts) entre Reporting y Core, pruebas de carga con **k6**, monitoreo opcional de contenedores con **cAdvisor**, pruebas automatizadas de interrupción (`fault-soa.py`) y dashboard de resiliencia.
- **Etapa 6 — CI/CD, Backups y Seguridad:** Pipelines de CI para los tres módulos Java, empaquetado versionado de imágenes Docker, scripts de backup y verificación de restauración (`backup-soa.py`, `restore-check.py`), soporte HTTPS/TLS opcional y endurecimiento de contenedores (`no-new-privileges`, puertos limitados a loopback).

---

## 4. Contratos de Integración y Flujo de Datos

### Contratos Asíncronos (RabbitMQ)

- **`contracts/events/v1/notification-dispatch.json` (`notification.dispatch.v1`):** Comando de despacho hacia `medicitas.notifications.queue`. Transporta el encabezado AMQP `traceparent` para continuidad de trazas.
- **`contracts/events/v1/appointment-event.json`:** Evento de dominio generado transaccionalmente desde `appointment_history` (creación, reprogramación, anulación, asistencia) hacia `medicitas.reporting.appointments.queue`. Minimiza datos personales (sin PII sensible como teléfono, correo o motivo de consulta).

### Contratos Síncronos Internos (Bloqueados en Nginx al exterior)

- **`POST /internal/v1/notifications/outcome` (`notification-outcome-v1.json`):** Protegido con `X-Internal-Token`. Permite al worker reportar el resultado (`sent`, `retry`, `failed`, `cancelled`, `ignored`) de forma idempotente antes de confirmar el ACK en RabbitMQ.
- **`GET /internal/v1/reporting/snapshot?from=YYYY-MM-DD&to=YYYY-MM-DD` (`reporting-snapshot-v1.json`):** Revalida el JWT y rol `ADMIN` contra Core y captura una instantánea consistente de hechos (especialidad, sede, estado) con expiración de 1 hora, evitando almacenar credenciales o usuarios duplicados en Reporting.

---

## 5. Guía de Configuración, Despliegue y Operación

### 5.1. Variables de Entorno (`.env`)

Partiendo de `.env.example`, asegúrate de definir credenciales seguras y distintas para cada componente:

```env
# Credenciales de demostración y administración
CLINIC_DEMO_DATA=true
DEMO_ADMIN_PASSWORD=admin123
DEMO_FRONT_DESK_PASSWORD=admision123
DEMO_DOCTOR_PASSWORD=doctor123
GRAFANA_ADMIN_USER=admin
GRAFANA_ADMIN_PASSWORD=grafana_dev_cambiar

# Bases de datos independientes (Etapa 4)
NOTIFICATION_DB_PASSWORD=notificaciones_dev_cambiar
REPORTING_DB_PASSWORD=reportes_dev_cambiar

# Seguridad interna entre servicios (mínimo 32 caracteres)
INTERNAL_NOTIFICATION_TOKEN=medicitas-interno-dev-cambiar-por-secreto-aleatorio

# Mensajería RabbitMQ
RABBITMQ_USER=medicitas
RABBITMQ_PASSWORD=medicitas_rabbit_dev_cambiar
RABBITMQ_MANAGEMENT_PORT=15672
MESSAGING_SIMULATE_FAILURE=false
MESSAGING_RETRY_MINUTES=10

# Trazabilidad OpenTelemetry (1.0 = 100% muestreo en desarrollo)
OTEL_SAMPLE_RATE=1.0
```

### 5.2. Comandos de Arranque (PowerShell / Terminal)

> **Importante:** Nunca ejecutes `docker compose down -v` si deseas conservar tus datos persistentes.

```powershell
# 1. Validar sintaxis de Docker Compose
docker compose config --quiet

# 2. Construir y levantar todos los servicios esperando estado healthy
docker compose up -d --build --wait --wait-timeout 300

# 3. Reiniciar Prometheus y Grafana para recargar dashboards y reglas
docker compose restart prometheus grafana

# 4. Verificar estado de contenedores
docker compose ps

# 5. Ejecutar cliente de escritorio JavaFX (apunta automáticamente a http://localhost:3000/api/v1)
.\scripts\run-kiosk.bat
```

### 5.3. Perfiles Opcionales (Herramientas, Carga, Monitoreo de Host y TLS)

```powershell
# Iniciar Adminer para inspección de bases de datos
docker compose --profile tools up -d adminer

# Ejecutar pruebas de carga con k6 (GET públicos, umbral p95 < 3s, fallos < 1%)
docker compose -f docker-compose.yml -f docker-compose.load.yml --profile load run --rm k6

# Activar cAdvisor (requiere host Linux; puede tener limitaciones en Docker Desktop/Windows)
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d

# Habilitar HTTPS/TLS local en puerto 3443 (requiere fullchain.pem y privkey.pem en secrets/tls/)
docker compose -f docker-compose.yml -f docker-compose.tls.yml up -d gateway
```

---

## 6. Acceso a Plataformas y Observabilidad

| Plataforma               | URL Local                               | Uso Principal                                                                                                   |
| :----------------------- | :-------------------------------------- | :-------------------------------------------------------------------------------------------------------------- |
| **Aplicación Web (SPA)** | `http://localhost:3000`                 | Interfaz principal de pacientes, admisión, médicos y administración.                                            |
| **Swagger UI (Core)**    | `http://localhost:3000/swagger-ui.html` | Documentación interactiva de los endpoints REST públicos.                                                       |
| **Grafana**              | `http://localhost:3001`                 | Dashboards aprovisionados (_SOA desarrollo_, _RabbitMQ y notificaciones_, _Resiliencia_), Explore Loki y Tempo. |
| **Prometheus**           | `http://localhost:9090`                 | Consulta de métricas PromQL (`up`, `http_server_requests_seconds_count`, `jvm_memory_used_bytes`, `pg_up`).     |
| **Alertmanager**         | `http://localhost:9093`                 | Gestión y enrutamiento de alertas de infraestructura y servicios.                                               |
| **Grafana Alloy**        | `http://localhost:12345`                | Estado de recolección y envío de logs de contenedores hacia Loki.                                               |
| **RabbitMQ Management**  | `http://localhost:15672`                | Inspección de exchanges, colas (`Ready`, `Unacked`), tasas de publicación y DLQ.                                |
| **Adminer (Opcional)**   | `http://localhost:8081`                 | Administrador web para las tres instancias PostgreSQL.                                                          |

### Consultas Rápidas de Diagnóstico

- **Loki (LogQL):**
  - Logs de Core: `{service="api-service"}`
  - Errores en Reportes: `{service="reporting-service"} |= "ERROR"`
  - Errores 5xx en Gateway: `{service="gateway"} | json | status >= 500`
- **Tempo (TraceQL):**
  - Buscar trazas completas desde Core hacia Outbox, RabbitMQ, Notification y Reporting usando `{ resource.service.name = "medicitas-core" }`. Retención configurada a **48 horas**.

---

## 7. Resiliencia, Pruebas y Mantenimiento Operativo

### 7.1. Parámetros del Circuit Breaker (Reporting → Core)

- **Timeouts:** 3 segundos de conexión, 10 segundos de lectura.
- **Resilience4j:** Ventana deslizante de 10 llamadas, mínimo 5 llamadas evaluadas, umbral de fallo del **50%**, estado abierto durante **30 segundos** y **2 llamadas** de prueba en estado semiabierto (_half-open_). Los errores cliente `4xx` no disparan la apertura del circuito y nunca se sirven datos cacheados sin revalidar autorización.

### 7.2. Suite de Pruebas Automatizadas

```powershell
# 1. Pruebas de integración Smoke (gateway, JWT, RBAC, métricas, trazabilidad, 3 bases)
python scripts/smoke-soa.py

# 2. Pruebas de tolerancia a fallos e interrupción controlada
python scripts/fault-soa.py
```

### 7.3. Reenvío Controlado de Mensajes en Dead Letter Queue (DLQ)

Tras diagnosticar y corregir la causa raíz de mensajes fallidos en RabbitMQ Management, es posible inspeccionar y reinyectar mensajes de forma segura conservando su ID y `traceparent`:

```powershell
# Consultar cantidad de mensajes pendientes en DLQ (sin modificar la cola)
docker compose run --rm --no-deps notification-service --spring.profiles.active=broker,dlq-replay --spring.main.web-application-type=none --dlq.replay.kind=notification

# Reenviar hasta 20 mensajes con confirmación explícita (usar kind=reporting para eventos de citas)
docker compose run --rm --no-deps notification-service --spring.profiles.active=broker,dlq-replay --spring.main.web-application-type=none --dlq.replay.kind=notification --dlq.replay.limit=20 --dlq.replay.confirm=true
```

### 7.4. Respaldo y Verificación de Restauración (Backups)

```powershell
# Generar dumps de las 3 bases PostgreSQL y manifiesto de integridad SHA256
python scripts/backup-soa.py

# Validar restauración en bases temporales aisladas (no sobrescribe datos activos)
python scripts/restore-check.py backups/<fecha>
```

---

## 8. Seguridad y Consideraciones para Producción

- **Controles aplicados en desarrollo:** Redes Docker aisladas por dominio, endpoints `/internal/` y `/actuator/prometheus` bloqueados en el Gateway público, ejecución sin privilegios elevados (`no-new-privileges`), puertos publicados restringidos a `loopback`, rotación de logs Docker, retención de 7 días en Loki y 15 días en Prometheus.
- **Requisitos obligatorios antes de pasar a Producción:**
  1. Sustituir todas las credenciales de desarrollo, tokens internos y secretos JWT por secretos robustos gestionados externamente.
  2. Desactivar la carga de datos demo (`CLINIC_DEMO_DATA=false`) y provisionar usuarios reales.
  3. Reemplazar el proveedor simulado de notificaciones por una integración real (SMTP/SMS) con claves de idempotencia externas.
  4. Configurar certificados TLS válidos emitidos por una CA confiable y cifrar los respaldos externos fuera del host.
  5. Auditar el acceso privilegiado al socket Docker de Grafana Alloy y aplicar políticas de retención y privacidad acordes a normativa de datos clínicos.
