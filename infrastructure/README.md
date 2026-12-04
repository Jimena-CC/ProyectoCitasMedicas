# MediCitas | Entorno SOA de desarrollo

## 1. Arranque en Windows (PowerShell)

Desde la raíz del proyecto, con Docker Desktop iniciado en modo Linux containers:

```powershell
Copy-Item .env.example .env
# Editar .env: cambiar las claves de PostgreSQL, Grafana y JWT.
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 300
docker compose ps
```

El `.env.example` incluye valores de demo que permiten arrancar localmente, no son secretos aptos para producción. Para generar un secreto JWT aleatorio desde PowerShell: `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))` (PowerShell 7). En Windows PowerShell 5.1 puedes usar `$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)`.

En Linux/macOS: `cp .env.example .env` y los mismos comandos Docker. Reserva aproximadamente 6–8 GB de RAM a Docker Desktop si el equipo lo permite; es una estimación, no una medición. El primer build descarga dependencias.

**Migración desde el Compose anterior:** mantén el nombre de proyecto Compose, la carpeta raíz original y `POSTGRES_USER`, `POSTGRES_DB`, `POSTGRES_PASSWORD` existentes para reutilizar `postgres_data`. Haz un backup antes de migrar. Cambiar las variables POSTGRES_* no modifica usuarios/contraseñas de un volumen inicializado. Usa `docker compose down --remove-orphans` antes de levantar la versión nueva si hay contenedores antiguos. No uses `down -v` salvo que quieras borrar datos. Si el nombre de proyecto cambia, Compose crea otro volumen.

## 2. Accesos y consumidores

| Componente | Dirección local |
|---|---|
| Backoffice React / gateway | http://localhost:3000 |
| API REST (web y escritorio) | http://localhost:3000/api/v1 |
| Swagger de núcleo | http://localhost:3000/swagger-ui.html |
| Salud del núcleo | http://localhost:3000/actuator/health |
| Grafana | http://localhost:3001 |
| Prometheus | http://localhost:9090 |
| Alertmanager | http://localhost:9093 |
| Alloy (estado de componentes) | http://localhost:12345 |
| PostgreSQL | localhost:5432 |
| Adminer (opcional) | http://localhost:8081 |

Los puertos publicados quedan enlazados a `127.0.0.1`. Los puertos Java 8080 y 8082 son internos. Nginx no publica Actuator de métricas ni su endpoint de estado interno. Cambiar WEB_PORT requiere revisar CORS, URL del escritorio y pruebas. Adminer: `docker compose --profile tools up -d adminer`.

Para el escritorio en Windows, desde la raíz:

```powershell
.\scripts\run-kiosk.bat
# Alternativa con Maven wrapper:
Set-Location desktop
.\mvnw.cmd javafx:run "-Dapi.url=http://localhost:3000/api/v1"
```

JavaFX se ejecuta en el host, no en Docker. En modo local sin Docker (`run-api.bat`), conserva el backend directo: `$env:API_URL = 'http://localhost:8080/api/v1'` y ejecuta `run-kiosk.bat`. Vite local sigue aceptando la URL directa a 8080; para conectarlo al Compose utiliza `$env:VITE_API_URL='http://localhost:3000/api/v1'` antes de `run-web.bat`.

## 3. Datos de prueba

La API conserva `DemoDataLoader` y sus datos originales de pacientes, médicos, cupos, citas y reportes. `CLINIC_DEMO_DATA=true` activa la inicialización en una base vacía (o usuarios si faltan). No se repuebla ni se cambian contraseñas automáticamente en una base existente. En `.env` se pueden personalizar las tres contraseñas de demo **antes de inicializar**:

| Usuario | Contraseña de demo por defecto | Rol |
|---|---|---|
| admin | admin123 | ADMIN |
| admision | admision123 | FRONT_DESK |
| dr.benavides | doctor123 | DOCTOR |

Otros médicos siguen la convención `dr.<apellido>` existente. Para una base ya inicializada, usa las herramientas de administración de usuarios. El arranque ya no escribe las contraseñas en el log. No usar datos clínicos reales en este entorno.

## 4. Arquitectura y límites de servicio

```mermaid
flowchart LR
    W[Web React] --> G[Nginx gateway]
    D[Desktop JavaFX] --> G
    G --> F[Nginx estático / SPA]
    G -->|api/v1 general| C[Core Java]
    G -->|api/v1/admin/reports| R[Reporting Java]
    C --> P[(PostgreSQL)]
    R --> P
    M[Prometheus] -. scrape .-> C
    M -. scrape .-> R
    E[Exporters PostgreSQL y Nginx] --> M
    A[Alloy] --> L[Loki]
    M --> V[Grafana]
    L --> V
    M --> T[Alertmanager]
```

- `api-service` es el núcleo transaccional: identidad, pacientes, catálogo, disponibilidad, citas, admisión, agenda médica, auditoría y notificaciones.
- `reporting-service` es un despliegue independiente: solo permite GET de `/api/v1/admin/reports/**` a ADMIN; utiliza el mismo JAR con configuración por rol, Hikari en modo read-only y Flyway, demo y job de notificaciones desactivados. El núcleo no permite rutas de reportes en Compose. Ambos validan JWT y consultan el estado actual del usuario. En el modo standalone sin Compose se conserva el conjunto de endpoints original.
- El gateway conserva la versión `/api/v1` y el contrato de clientes. Swagger del núcleo no incluye el controlador de reportes en Compose; su contrato existente se conserva en `ReportController.java` y documentación del repositorio.
- Las redes `app`, `data`, `monitor` separan tráfico según función. PostgreSQL sigue compartido. No hay independencia completa de persistencia, repositorios ni compilación; es una primera separación SOA de despliegue, no una migración total a microservicios autónomos. El modo read-only es una configuración de pool, no una frontera de permisos a nivel de usuario SQL. No escalar el núcleo sin coordinar sus jobs y la inicialización.
- Siguiente extracción sugerida: notificaciones con contrato de eventos/outbox y credenciales propias. No se añadió un broker sin un caso de integración implementado.

## 5. Monitoreo real

**Prometheus:** entra a Status > Targets. Los targets spring (core y reporting), postgres, nginx, prometheus, loki y alloy deben estar UP. Prueba en Query: `up`, `pg_up`, `nginx_up`, `jvm_memory_used_bytes`, `http_server_requests_seconds_count`.

**Grafana:** entra con las credenciales `GRAFANA_ADMIN_USER` y `GRAFANA_ADMIN_PASSWORD`. Abre Dashboards > MediCitas > MediCitas | SOA desarrollo. Verás disponibilidad, solicitudes, errores, p95, JVM, conexiones Hikari/PostgreSQL/Nginx y logs. Genera tráfico navegando o ejecutando el smoke test; algunas series aparecen solo cuando se ha usado el endpoint y ha transcurrido un scrape. En un volumen Grafana existente, cambiar la contraseña del `.env` no restablece el administrador automáticamente.

**Loki + Alloy:** en Grafana > Explore selecciona Loki. Consultas:

```logql
{service="api-service"}
{service="reporting-service"} |= "ERROR"
{service="gateway"} | json | status >= 500
{service=~"api-service|reporting-service|gateway"} |= "ID_DE_LA_SOLICITUD"
```

El gateway genera `X-Request-ID`, lo envía al Java y lo registra en JSON. El filtro Java lo incluye en MDC y en el header de respuesta. Es correlación de peticiones, no trazabilidad distribuida completa. No se incluyen OpenTelemetry/Tempo ni métricas de CPU/RAM por contenedor (cAdvisor) en esta entrega. Las métricas JVM y del proceso sí están disponibles. Las trazas de stack de aplicación están suprimidas en el patrón de consola Compose para reducir exposición de datos; los mensajes existentes pueden contener identificadores operativos. Los logs de Nginx no incluyen URI, query, cabeceras ni cuerpo. Solo los contenedores marcados `medicitas.logs=true` se recogen en Alloy; si levantas varios proyectos MediCitas usa el label `project` para distinguirlos. Docker socket montado incluso en modo `ro` sigue siendo un permiso de alto privilegio; solo desarrollo local confiable. Loki retiene 7 días, Prometheus 15 días o 2 GB y Docker rota archivos de logs. Loki no tiene cuota de espacio absoluta.

**Alertmanager:** Prometheus evalúa caída de targets, base no disponible y errores 5xx. Consulta http://localhost:9093. Se configuró un receptor local sin envío externo. Para pruebas controladas: `docker compose stop reporting-service`, espera el periodo de evaluación de alertas y verifica el target DOWN; restáuralo con `docker compose start reporting-service`. El núcleo sigue atendiendo citas una vez arrancado.

## 6. Validación y diagnóstico

```powershell
# Requiere Python 3 y datos/usuarios demo activos.
python scripts/smoke-soa.py
docker compose logs --tail 100 api-service reporting-service gateway alloy loki
docker compose exec prometheus promtool check config /etc/prometheus/prometheus.yml
docker compose exec prometheus promtool check rules /etc/prometheus/alerts.yml
docker compose exec gateway nginx -t
docker compose exec alloy alloy validate /etc/alloy/config.alloy
```

El smoke test no escribe citas: valida SPA, rutas, JWT, roles, reportes, métricas y correlación. El workflow API CI se ajustó al gateway y ejecuta el smoke test en integración. Detener sin borrar: `docker compose down`. Antes de producción: TLS, segregación de red y DB con credenciales de mínimo privilegio, revisión de autorización de kiosko público, rotación de secretos, privacidad clínica, backups, endurecimiento del socket, retención y pruebas reales de carga.

**Estado de la entrega:** se realizaron validaciones estáticas de archivos y referencias; no se pudo levantar Docker, resolver las dependencias Maven/npm ni ejecutar pruebas de integración en el entorno de elaboración. Valida los comandos anteriores en Docker Desktop antes de considerar la migración operativa.
