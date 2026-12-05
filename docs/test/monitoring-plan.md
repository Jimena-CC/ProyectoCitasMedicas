# Plan de monitoreo de MediCitas

**ProyectoCitasMedicas · Arquitectura SOA**  
Versión 1.0 · 4 de diciembre de 2026 · Propuesta operativa

## 1. Objetivo y alcance

Detectar y diagnosticar fallas que impidan consultar cupos, reservar, reprogramar o cancelar citas, atender desde el backoffice, consultar reportes o procesar notificaciones. El plan abarca el gateway, los clientes web y de escritorio, los tres servicios Java, sus bases PostgreSQL, la mensajería y el propio monitoreo.

El inventario proviene del ZIP de ProyectoCitasMedicas. Se revisaron archivos de despliegue, reglas, paneles, scripts y requisitos. El funcionamiento en ejecución, la recepción de avisos y el cumplimiento de los objetivos requieren validación en el entorno de destino. Los umbrales y plazos que se indican como propuestas deberán ajustarse con mediciones y responsables asignados.

**Herramientas.** El stack incluido cubre la operación inicial. Priorizar la entrega de avisos, la medición desde cada sede y las pruebas de restauración usando Alertmanager, los scripts del proyecto y el programador del sistema.

## 2. Componentes y señales

React (backoffice) y JavaFX (kiosco en el host) acceden por Nginx. El gateway dirige las rutas generales a Core y los reportes a Reporting. Core registra las citas y publica eventos mediante tablas *outbox*. RabbitMQ entrega eventos a Notification y Reporting. Reporting también consulta instantáneas de Core mediante un contrato HTTP interno protegido por un cortacircuitos. Cada servicio tiene su instancia PostgreSQL.

| Componente | Señales y verificación |
| --- | --- |
| **Nginx y web React** | Estado y conexiones mediante el exportador. Códigos, duración, upstream e identificador de petición por Loki. Incorporar un sondeo de página y API por el gateway. Probar carga de la SPA e inicio de sesión desde navegador tras cambios. |
| **Kiosco JavaFX** | Las métricas de Core reflejan solicitudes recibidas. Complementar desde el equipo del kiosco con arranque, conexión, selección de sede y especialidad, y consulta de cupos. Registrar sede, equipo e inicio y fin de falla. Compose carece de telemetría directa del cliente. |
| **Core (`api-service`)** | Actuator y Micrometer para salud, tráfico, códigos, percentiles, JVM y Hikari. Vigilar disponibilidad, reserva, reprogramación, cancelación y sesión. Verificar consistencia entre cita, cupo y evento con datos sintéticos. |
| **Reporting (`reporting-service`)** | Vigilar consultas y exportación con rol ADMIN, errores de instantáneas, circuito, eventos registrados y duplicados. Revisar la antigüedad de la última actualización efectiva al incorporar esa métrica. |
| **Notification (`notification-service`)** | Vigilar salud, procesamiento por resultado, errores del callback a Core y mensajes en la cola de fallos. El worker registra un resultado simulado vía Core. Si se incorpora un proveedor real, medir su confirmación de entrega por separado. |
| **RabbitMQ** | Comparar mensajes listos, sin ACK y en colas de fallos (DLQ), tanto de notificaciones como de eventos de citas. Distinguir si existe retención en el outbox, en el broker o en el consumo. |
| **Tres PostgreSQL** | `pg_up` por base, número de conexiones, tamaño y presión del pool Hikari. Revisar crecimiento, bloqueos y consultas lentas con acceso restringido. Medir espacio libre del host y de los volúmenes por separado. |
| **Docker y observabilidad** | Revisar salud y reinicios con Compose, y CPU y RAM por contenedor con cAdvisor si se habilita. Verificar Targets y Rules, alertas en Alertmanager, ingestión reciente en Loki y trazas recientes en Tempo. |

**Operación local.** Puertos predeterminados del host: gateway `3000`, Grafana `3001`, Prometheus `9090`, Alertmanager `9093`, RabbitMQ Management `15672` y Alloy `12345`. Prometheus recolecta y evalúa reglas cada 15 s. Grafana aprovisiona `medicitas-dev` para tráfico, códigos, latencia, pools, JVM y logs, `medicitas-messaging` para colas y outbox, y `medicitas-resilience` para circuito y, con el complemento de monitoreo, contenedores. OpenTelemetry envía trazas Java a Tempo. Alloy recoge logs Docker de servicios etiquetados con `medicitas.logs=true`.

## 3. Indicadores y objetivos

Usar America/Lima para el horario de atención y los cortes de informes. Acordar las horas y ubicaciones de medición por sede. Registrar los períodos sin datos como cobertura faltante. `up=1` verifica que el destino de recolección responde. Medir la disponibilidad de usuario desde su ruta de acceso.

| Indicador | Medición y criterio |
| --- | --- |
| **Disponibilidad web y API** | RNF-05 fija ≥99 % en horario de atención. Medir éxitos ÷ sondeos válidos por sede y canal, con corte mensual. Informar cobertura como sondeos válidos ÷ programados. Proponer sondeos de página y API cada minuto. Registrar aparte la comprobación del kiosco. |
| **Latencia de flujos críticos** | Observar p50, p95 y p99 por servicio y ruta en 5 min. Proponer aviso si el p95 supera durante 10 min los límites guía de 3 s para disponibilidad, 2 s para agenda o 5 s para reportes. Verificar RNF-04, RNF-14 y RNF-15 con sus pruebas de aceptación, incluidas una agenda con 60 citas y reportes de 12 meses con unas 250 mil citas. |
| **Códigos HTTP y errores** | Mostrar volumen por servicio, ruta y código. Revisar `201` de creación, `401`/`403` de autenticación y permisos, `404` de recurso o ruta, `409` de conflicto y `5xx` de fallos técnicos. Distinguir los 5xx de Spring de los 502/504 en Nginx. Calcular 5xx ÷ solicitudes de aplicación e informar el volumen de muestra. |
| **Éxito de citas** | Reservas, reprogramaciones y anulaciones completadas ÷ intentos válidos, por operación y canal. Usar el conteo HTTP como aproximación inicial y cotejarlo con el registro persistido. Clasificar conflictos esperados, fallos técnicos y abandonos por separado. Fijar la meta con la línea base. |
| **Mensajería y frescura** | Medir pendientes de outbox, listos, sin ACK, DLQ y resultados del worker. Proponer aviso si el evento más antiguo sin procesar supera 10 min, previa instrumentación de su edad. Para Reporting, medir el tiempo desde la última instantánea exitosa cuando el flujo esté en uso. |
| **Capacidad** | Umbrales iniciales propuestos: Hikari activas/máximo >80 % durante 10 min, memoria >85 % del límite de contenedor durante 10 min cuando exista, y disco libre <20 % durante 15 min cuando haya telemetría del host. Cotejar con reinicios, crecimiento y latencia. |
| **Recuperabilidad** | Registrar antigüedad del último respaldo completo, último resultado de restauración y tiempo de recuperación. Proponer RPO de 24 h (pérdida máxima tolerada) y RTO de 4 h (tiempo objetivo para recuperar el flujo), sujetos a aprobación y simulacros. |

### Consultas de referencia

`up{job="spring"}` distingue Core, Reporting y Notification por `service`. `pg_up` distingue las bases por `database_service`. `up{job="nginx"}` comprueba el exportador y `nginx_up` indica si ese exportador puede consultar Nginx.

En un panel de Grafana con fuente Prometheus, esta consulta estima el conteo por servicio y código en el período seleccionado.

```promql
sum by (service, status) (
  increase(http_server_requests_seconds_count{
    job="spring", uri=~"/api/v1(/.*)?"
  }[$__range])
)
```

Para percentiles, aplicar `histogram_quantile` sobre la tasa de `http_server_requests_seconds_bucket`, agregada por `le` y por el servicio o ruta elegidos. Si hay poco tráfico, revisar el recuento antes de interpretar el percentil. Esta consulta de Loki muestra los errores que observa el gateway.

```logql
{service="gateway"} | json | status >= 500
```

## 4. Alertas y atención de incidentes

### Reglas incluidas en el ZIP

| Regla | Activación configurada |
| --- | --- |
| `ScrapeTargetDown` y `DatabaseDown` | Críticas. `up=0` o `pg_up=0`, respectivamente, durante 1 min. |
| `ApiHighErrorRate` | Aviso. Más de 5 % de 5xx por servicio en 5 min, sostenido durante 5 min. Excluye Actuator. |
| `NotificationOutboxBacklog` y `AppointmentOutboxBacklog` | Avisos. Notificaciones vencidas o eventos de citas pendientes, respectivamente, durante 10 min. Miden persistencia de la condición. |
| `MessagesInDeadLetterQueue` | Aviso. Alguna DLQ de MediCitas con mensajes durante 1 min. |
| `ReportingSnapshotErrors` y `ReportingCircuitOpen` | Avisos. Aumento de errores de instantánea en 5 min sostenido durante 1 min, o circuito abierto durante 30 s. |

El receptor `local` permite revisar alertas en Alertmanager y carece de envío externo configurado. Configurar un canal del equipo (correo o webhook aprobado), ensayar disparo y resolución y diferenciar una caída de servicio de un fallo de exportador. Añadir avisos de sondeo, ausencia de datos, saturación y respaldo vencido al contar con sus señales. Con poco tráfico, exigir volumen suficiente o corroborar el impacto con el sondeo.

| Prioridad propuesta | Caso y acuse durante la cobertura acordada |
| --- | --- |
| **P1 · Crítica** | Reservas indisponibles en un canal principal, Core o su base caídos con impacto confirmado, o exposición de datos. Soporte escala a Operaciones de inmediato. Meta de acuse de 10 min. |
| **P2 · Alta** | Reporting o Notification degradados con citas operativas, DLQ creciente o degradación persistente. Meta de acuse de 30 min. Elevar a P1 según impacto. |
| **P3 · Preventiva** | Tendencia de capacidad, brecha aislada de cobertura o alerta ruidosa sin impacto actual. Revisar el siguiente día hábil. |

1. **Confirmar impacto.** Registrar hora, canal, sede y alcance. Probar desde el canal afectado y comparar gateway, Targets y códigos HTTP.
2. **Localizar causa.** Para 502/504, revisar el upstream. Para Core lento o con 5xx, revisar JVM, Hikari y PostgreSQL. Para trabajo asíncrono, revisar outbox, RabbitMQ, consumidor y DLQ. En Reporting, revisar instantáneas y circuito.
3. **Correlacionar y mitigar.** Usar `X-Request-ID` para buscar la petición en Nginx y Java, y `trace_id`, si está presente, para abrir la traza en Tempo. Operaciones coordina con Desarrollo. Antes de reprocesar una DLQ, comprobar la causa, la idempotencia y el posible envío duplicado. Escalar posibles exposiciones a Seguridad y preservar evidencia con acceso restringido.
4. **Confirmar recuperación.** Repetir el flujo, comprobar la resolución de la alerta y estabilización de colas. Registrar inicio, detección, acuse, recuperación, impacto, causa y acción con responsable y fecha.

## 5. Frecuencia, informes y responsables

Designar titular, suplente y horario de cobertura para cada rol antes del piloto.

| Frecuencia | Trabajo, evidencia y responsable |
| --- | --- |
| **Continua** | Prometheus recolecta y evalúa. Operaciones gestiona avisos. Soporte valida impacto por cliente y abre incidentes. |
| **Diaria** | Soporte revisa P1/P2, códigos, outbox, DLQ y cobertura por sede. Operaciones comprueba el respaldo de las tres bases. Resumen de fallos, estado y pendientes. |
| **Semanal** | Operaciones y Desarrollo revisan p95, tasa y volumen de fallos, conexiones, disco y acumulación en colas. Informe de tendencias con acciones asignadas. |
| **Mensual** | Operaciones consolida disponibilidad, cobertura y recuperación. Desarrollo ajusta paneles y propone umbrales. Seguridad revisa exposición, accesos y auditoría. Ensayar restauración y registrar RPO/RTO observados y acciones. |
| **Por despliegue** | Desarrollo ejecuta el smoke y compara señales con la línea base. Soporte comprueba el flujo desde el cliente. Operaciones valida reglas y registra la versión desplegada. |

Cada informe incluye período, ambiente, versión, alcance medido, objetivo, resultado, cobertura, incidentes y responsables. Tras un P1, revisar causa y detección, asignar correcciones y verificar su eficacia en el siguiente ensayo o despliegue.

## 6. Seguridad, retención y recuperación

- **Datos clínicos.** Usar datos sintéticos en pruebas. Excluir de logs, trazas, etiquetas métricas y tickets los nombres, DNI, diagnósticos, cuerpos de formularios, JWT, contraseñas y secretos. Usar solo metadatos operativos necesarios en la evidencia.
- **Controles.** Revisar `401` y `403` junto con eventos auditados, permisos por rol, vencimiento de certificados en despliegues TLS y acceso a herramientas, bases y broker. Verificar el alcance interno de las métricas Actuator. Revisar el acceso de Alloy al socket Docker y los privilegios de cAdvisor antes de usarlos en otro entorno.
- **Retención.** Prometheus está configurado con 15 días y límite de 2 GB, Loki con 7 días y Tempo con 48 h. Vigilar los volúmenes y archivar agregados antes de expirar las series para preparar el informe mensual. Verificar por separado los eventos y la retención de auditoría exigidos por RNF-13 (al menos dos años).
- **Respaldo.** Programar respaldo de las tres bases y antes de cambios de esquema. Coordinar la detención de escrituras, incluidas las de los workers, para un corte consistente. Usar `scripts/backup-soa.py`, verificar los tres archivos y el manifiesto SHA-256 y guardar copia protegida fuera del host. Definir cómo recuperar configuración y mensajería o reconciliar eventos pendientes.
- **Restauración.** Ejecutar `python scripts/restore-check.py RUTA_DEL_RESPALDO` en un entorno controlado para verificar hashes y restaurar en bases temporales. En un ensayo integral, comprobar consistencia de cita, cupo y eventos, y medir el tiempo hasta recuperar el flujo.

## 7. Puesta en marcha y validación

1. **Validar el stack.** Desde la raíz, revisar `docker compose ps` y los Targets de Prometheus. Comprobar la configuración y las reglas montadas con `promtool check config` y `promtool check rules` en el contenedor. Verificar los tres dashboards, logs con correlación y una traza Java reciente.
2. **Probar avisos y degradación.** Configurar el receptor y comprobar detección, entrega y resolución en desarrollo. Ejecutar `python scripts/smoke-soa.py` para web, enrutamiento, sesión, reportes y métricas. En desarrollo aislado, `python scripts/fault-soa.py` detiene y recupera Reporting. Verifica que Core sigue respondiendo durante ese intervalo.
3. **Medir desde el usuario.** Reutilizar las comprobaciones HTTP en una tarea programada desde un equipo independiente del host de Compose, ubicado en la red de la sede. Validar página y consulta de cupos sin escribir, comprobando el código y el contenido esperado. Ejecutar el recorrido manual del kiosco al inicio y tras despliegues. Ensayar crear, reprogramar y cancelar citas sintéticas, y verificar persistencia y eventos.
4. **Establecer la línea base.** Usar k6 con el complemento `docker-compose.load.yml` para la primera prueba de catálogo. El escenario incluido consulta sedes y especialidades. Ampliar las pruebas para disponibilidad, agenda y reportes según sus requisitos. Revisar al cabo de dos semanas tráfico, alertas y cobertura antes de fijar umbrales.

**Criterio de aceptación del piloto.** Los tres servicios y las tres bases son visibles. Existe evidencia de una alerta entregada y resuelta, un sondeo desde el punto de acceso del usuario, una reserva sintética con su evento verificado y una restauración de prueba de las tres bases.

### Cuándo añadir herramientas

- **Disponibilidad y TLS.** Si las comprobaciones programadas resultan insuficientes, considerar Prometheus Blackbox Exporter desde un punto independiente. La medición debe sobrevivir a la caída del host observado.
- **Capacidad del host.** Si se necesita alertar por disco o recursos del host y la plataforma carece de esas señales, considerar Node Exporter para Linux o windows_exporter para Windows. cAdvisor ya está incluido como complemento para contenedores.
- **Kioscos.** Considerar telemetría del cliente cuando la cantidad de sedes dificulte las comprobaciones manuales. Empezar por estado, versión y conectividad, sin almacenar datos del paciente.

## Fuentes del plan

- *PLAN DE MONITOREO*, Universidad Tecnológica del Perú, 2024, pp. 4–9. Referencia para estructura, indicadores, frecuencias, informes, roles y mejora.
- ProyectoCitasMedicas, ZIP adjunto. Arquitectura y despliegue en el [README raíz](../README.md), [Compose base](../docker-compose.yml), [complemento de monitoreo](../docker-compose.monitoring.yml), [complemento de carga](../docker-compose.load.yml) y [complemento TLS](../docker-compose.tls.yml). El README de infraestructura conserva descripciones de una etapa anterior. Se priorizaron las configuraciones del ZIP.
- Observabilidad en [Prometheus](../infrastructure/prometheus/prometheus.yml), [reglas](../infrastructure/prometheus/alerts.yml), [Alertmanager](../infrastructure/alertmanager/config.yml), [dashboards](../infrastructure/grafana/dashboards/), [Alloy](../infrastructure/alloy/config.alloy), [Loki](../infrastructure/loki/config.yml) y [Tempo](../infrastructure/tempo/config.yml).
- Objetivos en [requisitos de Fase 1](requirements/requirements-specification.md) y [requisitos de backoffice](requirements/backoffice-requirements-specification.md). Pruebas y recuperación en [scripts de operación](../scripts/) y en el [escenario k6](../tests/load/smoke.js).
