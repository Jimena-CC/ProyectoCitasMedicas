# Reglas Generales del Repositorio - ProyectoCitasMedicas

Bienvenido al repositorio oficial del **ProyectoCitasMedicas**. Este documento establece las normas de desarrollo, la estructura del proyecto, el flujo de trabajo con Git/GitHub, las reglas de Integración Continua / Despliegue Continuo (CI/CD), y los estándares de calidad que todos los integrantes del equipo deben cumplir durante las **18 semanas** de desarrollo.

---

## 1. Información General del Proyecto

- **Nombre del Repositorio:** `ProyectoCitasMedicas`
- **Curso / Contexto:** Proyecto Integrador de Desarrollo de Software (18 Semanas)
- **Objetivo Central:** Al finalizar el curso, el estudiante construye soluciones informáticas a problemas específicos utilizando las tecnologías aprendidas hasta el momento, las cuales definirán el alcance de la solución elaborada.
- **Stack Tecnológico:**
  - **Lenguaje Principal:** Java
  - **Backend (API):** Java Spring Boot
  - **Cliente Desktop (App):** Java (JavaFX / Swing)
  - **Backoffice Web:** React 19 + Vite + TypeScript + Tailwind CSS v4 + AlignUI
  - **Base de Datos:** PostgreSQL
  - **Control de Versiones:** Git & GitHub

---

## 2. Equipo de Desarrollo

| Nombre Completo    | Código de Estudiante | Usuario de GitHub | Rol / Responsabilidad |
| :----------------- | :------------------- | :---------------- | :-------------------- |
| _(Agregar Nombre)_ | _(Agregar Código)_   | `@eslimdaga`      | Desarrollador         |
| Melissa            | `U22302923`          | `@Melissa-stars`  | Desarrollador         |
| Jimena             | `U22237919`          | `@Jimena-CC`      | Desarrollador         |
| Stefano            | `U23261601`          | `@svamnpent`      | Desarrollador         |
| Mateo              | `U23203172`          | `@elPiveDc`       | Desarrollador         |

---

## 3. Arquitectura General del Sistema

El sistema implementa una **Arquitectura Orientada a Servicios (SOA)** orquestada con **Docker Compose**, desacoplando los canales de presentación, el punto único de entrada, los servicios de negocio, la mensajería asíncrona, la persistencia autónoma y el plano de observabilidad:

```text
+---------------------------+
| Kiosko de Escritorio      | HTTP/HTTPS (JSON)
| /desktop (JavaFX 21 .exe) | -----------------+
+---------------------------+                  |
                                               v
+---------------------------+        +---------------------+        +---------------------------+
| Backoffice Web (Navegador)| -----> | API Gateway (Nginx) | -----> | web-frontend (SPA React)  |
| Admisión · Médico · Admin |  +JWT  | :3000 / TLS :3443   |        +---------------------------+
+---------------------------+        +----+-----------+----+
                                          |           |
                          /api/v1/**      |           +--------------------+ /api/v1/admin/reports/**
                                          v                                v
                     +------------------------+     +---------------------------+
                     | api-service (Core)     |<----| reporting-service         |
                     | /api · Spring Boot 4.1 |     | /services/reporting-*     |
                     | JWT · RBAC · Outbox    |     | CSV/XLSX · Resilience4j   |
                     +----+--------------+----+     +--+--------------+---------+
                          |              |             ^              |
                     JDBC |     Outbox   |  appt.*.v1  |         JDBC |
                          v     (AMQP)   v             |              v
                  +--------------+   +----------------------+   +---------------+
                  | postgres-db  |   | RabbitMQ 4.1 (AMQP)  |   | reporting-db  |
                  | (Core + DB   |   | medicitas.events     |   | (Snapshots +  |
                  |  Triggers)   |   | + Quorum Queues/DLQ  |   |  EventJournal)|
                  +--------------+   +----------+-----------+   +---------------+
                                                |
                                                | notification.dispatch.v1
                                                v
                                     +---------------------------+   JDBC   +-----------------+
                                     | notification-service      | -------> | notification-db |
                                     | /services/notification-*  |          | (Idempotencia)  |
                                     | Worker AMQP · dlq-replay  |          +-----------------+
                                     +-------------+-------------+
                                                   | POST /internal/v1/notifications/outcome
                                                   +---> api-service (X-Internal-Token)

  [Observabilidad y Alertas — Red monitor]: Prometheus · Alertmanager · Grafana · Loki · Alloy · Tempo · Exporters
  [Respaldos en Host]: scripts/backup-soa.py y scripts/restore-check.py (dumps SHA-256 de las 3 bases PostgreSQL)
```

1. **Desktop Client (`/desktop`):** Kiosko de autoatención para pacientes empaquetado como instalador nativo Windows (`MediCitas Kiosko.exe` con `jpackage` y `scripts/setup-kiosk.ps1`). Consume el API Gateway por HTTP/HTTPS (JSON) sin acceso directo a las bases de datos.
2. **Backoffice Web (`/web`):** Aplicación SPA en React 19 + Vite 8 + TypeScript + AlignUI para el personal interno (Admisión, Médico y Administración), servida en contenedor interno (`web-frontend`) detrás del Gateway y autenticada con JWT Bearer según rol. Decisión técnica en [`docs/architecture-decisions/web-frontend-decision.md`](docs/architecture-decisions/web-frontend-decision.md).
3. **API Gateway (`gateway` — Nginx 1.28):** Punto único de entrada (`:3000`, o `:3443` con `docker-compose.tls.yml`). Sirve la SPA, enruta `/api/v1/**` hacia `api-service` y `/api/v1/admin/reports/**` hacia `reporting-service`, inyecta `X-Request-ID` y bloquea rutas internas (`/internal/` y `/actuator/*`).
4. **Core Service (`/api` — `api-service`):** Núcleo transaccional en Spring Boot 4.1 / Java 21. Gestiona identidad (JWT/RBAC), pacientes, catálogos, disponibilidad, citas, admisión, agenda médica, auditoría (Ley 29733), endpoints internos protegidos y publicación de eventos mediante **Transactional Outbox** (triggers PL/pgSQL).
5. **Reporting Service (`/services/reporting-service` — `reporting-service`):** Servicio independiente para reportes estadísticos (citas, inasistencia, ocupación) y exportación CSV/XLSX (Apache POI). Se integra con Core mediante **Circuit Breaker** (Resilience4j) y consume eventos de citas (`appointment.*.v1`) sin PII sensible.
6. **Notification Service (`/services/notification-service` — `notification-service`):** Worker asíncrono consumidor de RabbitMQ para despacho de notificaciones con control de idempotencia (`dispatch_receipt`), reintentos, reporte de resultados a Core (`X-Internal-Token`) y perfil CLI `dlq-replay`.
7. **Mensajería y Persistencia Autónoma:** **RabbitMQ 4.1** gestiona el intercambio `medicitas.events` con colas Quorum y Dead Letter Queues (`medicitas.dead`). Cada servicio administra su propia instancia **PostgreSQL 15** con migraciones Flyway (`postgres-db`, `reporting-db` y `notification-db`, las dos últimas en redes `internal: true`), respaldadas y verificadas con `scripts/backup-soa.py` y `scripts/restore-check.py`.
8. **Observabilidad, Alertas y Operación:** Stack centralizado en red `monitor` con **Prometheus**, **Alertmanager** (reglas en `alerts.yml`), **Grafana** (3 dashboards aprovisionados), **Loki + Alloy** (logs centralizados), **OpenTelemetry + Tempo** (trazabilidad distribuida con `traceparent`) y exporters de PostgreSQL y Nginx, más perfiles opcionales (`adminer`, `k6`, `cadvisor`).

> **Documentación y diagramas de arquitectura:**
> - Guía técnica unificada: [`docs/architecture-decisions/SOA/arquitectura_soa_unificada_medicitas.md`](docs/architecture-decisions/SOA/arquitectura_soa_unificada_medicitas.md)
> - Diagramas UML: [Capas SOA](docs/diagrams/architecture/soa-layers-diagram.puml) · [Despliegue Básico](docs/diagrams/architecture/deployment-diagram.puml) · [Despliegue Específico](docs/diagrams/architecture/deployment-specific-diagram.puml) · [Monitoreo](docs/diagrams/architecture/monitoring-diagram.puml)

---

## 4. Cómo ejecutar el proyecto

Ambos scripts compilan la primera vez y luego arrancan **una sola JVM** por módulo, con la memoria acotada. Ejecutarlos con `mvn spring-boot:run` / `mvn javafx:run` deja encendida además la JVM de Maven y duplica el consumo (≈590 MB frente a ≈300 MB).

```bash
./scripts/run-api.sh        # API en http://localhost:8080/api/v1 (base en memoria con datos de demostración)
API_URL=http://localhost:8080/api/v1 ./scripts/run-kiosk.sh  # Kiosko conectado a API local sin Docker
./scripts/run-web.sh        # Backoffice Web en http://localhost:5173 (instala dependencias si faltan; requiere Node 22+)
```

En Windows existen los equivalentes `scripts\run-api.bat`, `scripts\run-kiosk.bat` y `scripts\run-web.bat`.

Opciones útiles del kiosko:

| Opción | Para qué sirve |
| :--- | :--- |
| `--demo-stub` | Datos simulados dentro de la app: no necesita API ni base de datos. |
| `--kiosk` | Pantalla completa, como en el kiosko físico. |
| `--build` | Fuerza recompilar antes de arrancar. |

Documentos de prueba: **45871236** (Lucía Paredes, con seguro Rímac y una cita reservada) y **70123456** (Diego Salazar, atención particular).

Usuarios del Backoffice Web (datos de demostración): `admin` / `admin123` (Administrador), `admision` / `admision123` (Admisión) y `dr.benavides` / `doctor123` (Médico). Más detalles en [`web/README.md`](web/README.md).

Para levantar el entorno SOA con PostgreSQL, gateway y observabilidad, consulta [la guía de desarrollo SOA](infrastructure/README.md). El kiosko utiliza ahora `http://localhost:3000/api/v1` por defecto. Para el modo sin Docker, indica `API_URL=http://localhost:8080/api/v1` explícitamente (PowerShell: `$env:API_URL = "http://localhost:8080/api/v1"`).

## 5. Estructura de Directorios del Repositorio

El directorio raíz `ProyectoCitasMedicas` estará estructurado de la siguiente manera:

```text
ProyectoCitasMedicas/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.md
│   │   └── feature_request.md
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/
│       ├── api-ci.yml
│       ├── desktop-ci.yml
│       └── web-ci.yml
├── docs/
│   ├── README.md
│   ├── api-contract.md
│   ├── web-frontend-decision.md
│   ├── database/
│   │   └── initial_schema.sql
│   ├── diagrams/
│   ├── prototype/
│   ├── screens.md
│   └── screens/
│       └── img/
├── api/
│   ├── README.md
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/medicitas/api/
│       └── test/java/com/medicitas/api/
├── desktop/
│   ├── README.md
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/medicitas/kiosk/
│       └── test/java/com/medicitas/kiosk/
├── web/
│   ├── README.md
│   ├── package.json
│   └── src/
│       ├── app/            # router, layout y navegación por rol
│       ├── components/     # componentes compartidos y AlignUI (ui/)
│       ├── features/       # auth, admission, doctor, admin
│       └── lib/            # cliente tipado de la API, sesión, formateadores
├── scripts/
│   ├── run-api.sh / .bat
│   ├── run-kiosk.sh / .bat
│   └── run-web.sh / .bat
├── .gitignore
└── README.md
```

### Descripción de Componentes y READMEs Internos

#### A. Directorio Raíz (`/`)

- **`README.md` (Raíz):** Visión general del repositorio, estado del proyecto, instrucciones de clonado e instalación rápida, tabla de integrantes y enlaces a subdirectorios.

#### B. Directorio de Documentación (`/docs`)

- **Propósito:** Almacenar diagramas de arquitectura, casos de uso, especificaciones de la API, modelo entidad-relación de PostgreSQL y actas de reuniones.
- **`docs/README.md`:** Explica el índice de documentos disponibles, normas para documentar en Markdown y mantenimiento del modelo de datos.

#### C. Directorio API Backend (`/api`)

- **Propósito:** Proyecto Java autónomo que contiene el servidor backend, la configuración de conexión a PostgreSQL y los controladores REST.
- **`api/README.md`:** Explica las dependencias, configuración del archivo `application.properties` / `environment variables`, endpoints expuestos, comandos para compilar (`mvn clean install` o `gradle build`) y ejecución local.

#### D. Directorio Aplicación de Escritorio (`/desktop`)

- **Propósito:** Proyecto Java autónomo con la interfaz gráfica de usuario (GUI) para la gestión de citas médicas.
- **`desktop/README.md`:** Explica los requisitos de ejecución (JRE/JDK), configuración para conectar la app a la API (`api.url`), compilación del ejecutable `.jar` y guías de la interfaz.

#### E. Directorio Backoffice Web (`/web`)

- **Propósito:** Aplicación web del personal (Admisión, Médico y Administración) en React + Vite + TypeScript con el sistema de diseño AlignUI. Consume la API con JWT y navega según el rol.
- **`web/README.md`:** Explica los requisitos (Node 22+), comandos (`npm run dev`, `build`, `lint`, `typecheck`), variables (`VITE_API_URL`), estructura por feature, cómo agregar componentes AlignUI y las credenciales de demostración.

---

## 6. Convenciones de Commits (Conventional Commits)

Todos los mensajes de commit deben seguir la sintaxis estandarizada:

```text
<tipo>(<alcance>): <descripción corta en imperativo>
```

### Tipos Permitidos:

- `feat`: Nueva funcionalidad (ej. `feat(api): agregar endpoint de autenticación JWT`).
- `fix`: Corrección de errores/bugs (ej. `fix(desktop): corregir validación de fecha en formulario`).
- `docs`: Cambios solo en la documentación (ej. `docs(readme): actualizar tabla de integrantes`).
- `style`: Cambios de formato (espacios, formato de código, comas) sin modificar lógica.
- `refactor`: Refactorización de código sin cambiar funcionalidad externa.
- `test`: Adición o modificación de pruebas unitarias/integración.
- `chore`: Tareas secundarias o herramientas de construcción (ej. actualización de `pom.xml`).

---

## 7. Estrategia de Ramificación (GitFlow Simplificado)

Queda **estrictamente prohibido** hacer `commit` o `push` directo en la rama `main` o `develop`.

- `main`: Rama de producción/entrega final. Solo código estable y probado.
- `develop`: Rama principal de integración.
- **Ramas Temáticas (Feature/Fix):**
  - `feature/<modulo>-<descripcion>` (ej. `feature/api-login`, `feature/desktop-citas`)
  - `fix/<modulo>-<descripcion>` (ej. `fix/api-postgres-connection`)

---

## 8. Reglas de Pull Requests (PR) y Issues

1. **Creación de PR:**
   - Las ramas deben solicitar fusionarse hacia `develop`.
   - El título del PR debe seguir el formato de commit: `feat(api): implementar registro de médicos`.
   - Se debe completar el **Pull Request Template** obligatorio.

2. **Revisión y Aprobación:**
   - Todo PR requiere mínimo **1 revisión y aprobación (Code Review)** de otro integrante del equipo.
   - Ningún desarrollador puede aprobar su propio PR.
   - La suite de pruebas de CI debe pasar con éxito antes del merge.

3. **Estrategia de Merge:**
   - Se prefiere **Squash and Merge** para mantener un historial limpio en `develop`.

---

## 9. Integración Continua (CI) y Despliegue Continuo (CD)

### Integración Continua (CI)

A través de **GitHub Actions**, se ejecutarán los siguientes flujos de trabajo ante cada `push` o `Pull Request` hacia `develop` o `main`:

- **Compilación:** Verificación de que los módulos Java (`api` y `desktop`) compilen sin errores, y que el módulo `web` pase lint, verificación de tipos y compilación (`web-ci.yml`).
- **Pruebas Automatizadas:** Ejecución de pruebas unitarias (JUnit / Mockito).
- **Análisis Estático de Código:** Verificación de formato y buenas prácticas (Checkstyle / SpotBugs).
- **Verificación de BD:** Validación de scripts SQL de PostgreSQL.

### Despliegue Continuo (CD) / Empaquetado

- **API:** Generación automatizada del artefacto `api-service.jar` o despliegue en entorno de pruebas/servidor cloud al realizar merge a `main`.
- **Desktop:** Generación automatizada del ejecutable distribuible de la aplicación de escritorio (`desktop-app.jar`) publicado en los **GitHub Releases** del repositorio.

---

## 10. Reglas de Calidad de Código en Java

1. **Nombrado:**
   - Clases e Interfaces: `PascalCase` (ej. `CitaMedicaController`).
   - Métodos y Variables: `camelCase` (ej. `obtenerCitasPorPaciente`).
   - Constantes: `UPPER_SNAKE_CASE` (ej. `MAX_INTENTOS_LOGIN`).
2. **Tratamiento de Excepciones:** No dejar bloques `catch` vacíos. Usar excepciones personalizadas y logging.
3. **Buenas Prácticas:** Inyección de dependencias, bajo acoplamiento y alta cohesión. Uso de variables de entorno para credenciales de PostgreSQL.


## Actualización SOA — Etapa 4

Ver [guía de autonomía, actualización y pruebas](docs/ETAPA-4-AUTONOMIA.md). Esta versión separa los proyectos Java y las bases de datos de Core, Reporting y Notification, con contratos internos versionados, Outbox de eventos de citas y propagación de trazas. Conservar `.env` y añadir las tres variables nuevas antes de levantar Compose.

## Cierre SOA
Consultar [Etapas 5 y 6](docs/ETAPA-5-6-CIERRE.md) para resiliencia, carga, backups y entrega.
