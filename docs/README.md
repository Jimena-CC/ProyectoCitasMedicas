# Documentación del Proyecto - Citas Médicas

Este directorio reúne la documentación técnica, de diseño, pruebas y operación de MediCitas.

Los nombres de archivos, carpetas e identificadores del código están en inglés. El contenido explicativo y los textos que ve el paciente se mantienen en español.

## Requisitos y alcance

| Documento | Contenido |
| --- | --- |
| [Requisitos de Fase 1](requirements/requirements-specification.md) | Requerimientos funcionales (RF-01 a RF-14) y no funcionales (RNF-01 a RNF-08) de la API y el kiosco. |
| [Requisitos del backoffice](requirements/backoffice-requirements-specification.md) | Requerimientos funcionales (RF-15 a RF-36) y no funcionales (RNF-09 a RNF-19) para Admisión, Médico y Administrador. |
| [Casos de uso](diagrams/use-cases/use-cases.md) | Casos CU-001 a CU-027, con actores, requisitos relacionados y fase. |
| [Actores del sistema](requirements/actors.md) | Actores por fase y canal, tanto del kiosco como del backoffice. |
| [Perfil de la clínica](clinic-profile.md) | Perfil de la Clínica Anglo Americana y sus especialidades. |

## Arquitectura y diseño

| Documento | Contenido |
| --- | --- |
| [Arquitectura SOA de MediCitas](architecture-decisions/SOA/arquitectura_soa_unificada_medicitas.md) | Servicios, persistencia, mensajería, despliegue y observabilidad. |
| [Tecnologías](architecture-decisions/technologies.md) | Tecnologías del proyecto y justificación de las decisiones. |
| [Propuestas de solución](architecture-decisions/technical-solution-proposals.md) | Alternativas evaluadas y solución elegida. |
| [Contrato de la API](architecture-decisions/api-contract.md) | Contrato REST que consumen el kiosco JavaFX y el backoffice. |
| [Decisión sobre el frontend web](architecture-decisions/web-frontend-decision.md) | Comparación entre Thymeleaf y SPA, con arquitectura, seguridad y despliegue del módulo web. |
| [Esquema inicial de PostgreSQL](../api/src/main/resources/db/migration/V1__init_schema.sql) | Migración base de Flyway. Los cambios posteriores se encuentran en el [directorio de migraciones](../api/src/main/resources/db/migration/). |

## Pruebas

| Documento | Contenido |
| --- | --- |
| [Plan de pruebas funcionales](test/functional-test-plan.md) | Casos de prueba, requisitos asociados, pasos, resultados esperados y estrategia de ejecución. |
| [Índice de la matriz de pruebas](test/test-matrix/README.md) | Acceso a la priorización por riesgo, la validación por componente, los criterios, los casos y ciclos, y la trazabilidad de requisitos. |

## Monitoreo y mantenimiento

| Documento | Contenido |
| --- | --- |
| [Plan de monitoreo](test/monitoring-plan.md) | Métricas, paneles, alertas y respuesta a incidentes para los servicios y clientes de MediCitas. |
| [Plan de mantenimiento](test/maintenance-plan.md) | Actividades, frecuencia, responsables, respaldo y recuperación, y bitácora de intervención. |

## Prototipo y material de presentación

| Documento | Contenido |
| --- | --- |
| [Prototipo navegable](prototype/README.md) | Flujo de reserva con capturas de sus ocho pantallas. |
| [Pantallas del kiosco](screens/screens.md) | Capturas de la aplicación JavaFX, disponibles en [formato PNG](screens/img/). |
| [Fe de erratas de la presentación](errata/presentation-errata.md) | Correcciones de numeración, títulos y diagramas de la presentación externa. |

## Diagramas

El workflow [Renderizar Diagramas PlantUML](../.github/workflows/documents-img.yml) genera PNG y SVG en la subcarpeta `img/` de cada diagrama. Se ejecuta cuando un PR hacia `develop` cambia archivos PlantUML o cuando se inicia manualmente.

| Diagrama | Contenido |
| --- | --- |
| [Arquitectura de componentes](diagrams/architecture/img/architecture-diagram.svg) | Vista general de los componentes de la solución. |
| [Capas SOA](diagrams/architecture/soa-layers-diagram.puml) | Organización por capas de servicios, clientes e infraestructura. |
| [Despliegue general](diagrams/architecture/deployment-diagram.puml) | Distribución de componentes en el entorno de ejecución. |
| [Despliegue detallado](diagrams/architecture/deployment-specific-diagram.puml) | Servicios y sus relaciones en el entorno SOA. |
| [Monitoreo](diagrams/architecture/monitoring-diagram.puml) | Componentes y flujos de observabilidad. |
| [Diagrama de clases](diagrams/architecture/class-diagram.puml) | Entidades, servicios y controladores de la API y el backoffice. |
| [Casos de uso](diagrams/use-cases/use-case-diagram.puml) | Casos CU-001 a CU-027 por fase y actor. |
| [Modelo conceptual](diagrams/conceptual-model/conceptual-model.puml) | Entidades principales y sus relaciones. |
| [Modelo lógico](diagrams/logical-model/logical-model.puml) | Estructura lógica de datos. |
| [Modelo físico](diagrams/physical-model/physical-model.puml) | Modelo de datos en PostgreSQL 15. |
| [Reserva actual](diagrams/processes/current/01-current-process.puml) | Proceso de reserva en ventanilla o central y problemas identificados. |
| [Reserva en kiosco](diagrams/processes/proposed/01-proposed-main-process.puml) | Proceso de reserva propuesto, con reintentos ante cupo tomado o cita duplicada. |
| [Anulación en kiosco](diagrams/processes/proposed/02-process-cancellation.puml) | Anulación de la cita y liberación del cupo. |
| [Reprogramación en kiosco](diagrams/processes/proposed/03-process-reschedule.puml) | Cambio de cupo y reintento ante un cupo tomado. |
| [Confirmaciones y recordatorios](diagrams/processes/proposed/04-process-notifications.puml) | Proceso propuesto de notificaciones programadas y reintentos. |
| [Atención médica](diagrams/processes/proposed/05-process-doctor-attendance.puml) | Sesión, agenda, asistencia o inasistencia, historial y auditoría. |
| [Agendamiento en Admisión](diagrams/processes/proposed/06-process-front-desk-booking.puml) | Búsqueda de paciente, validación del seguro y reserva con canal `FRONT_DESK`. |
| [Conexión del kiosco con la API](diagrams/processes/proposed/07-kiosk-api-layer.puml) | Paquetes JavaFX y responsabilidades de `ApiClient`. |
