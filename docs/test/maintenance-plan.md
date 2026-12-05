# Plan de mantenimiento de MediCitas

**ProyectoCitasMedicas · Arquitectura SOA**  
Versión 1.0 · Diciembre de 2026 · Propuesta operativa

## Objetivo y alcance

Mantener disponibles la consulta de cupos, las reservas y los flujos de admisión y agenda, conservar la integridad de los datos de citas y recuperar el servicio ante fallas. El alcance incluye el kiosco JavaFX en el host, el backoffice React, el gateway Nginx, los servicios Core, Reporting y Notification, RabbitMQ, las tres instancias PostgreSQL y el stack de observabilidad en Docker Compose.

El cronograma y los objetivos de recuperación se proponen para un piloto. Operaciones debe acordar horarios, titulares y suplentes antes de aplicarlos. El repositorio ya incluye scripts y workflows para comprobar cambios. El equipo informa que los workflows y las pruebas programadas están en verde. Las intervenciones registradas en este plan son actividades a realizar.

## 1. Tipos de mantenimiento

| Tipo | Actividades en MediCitas |
| --- | --- |
| **Preventivo** | Revisar alertas, reinicios, espacio y rotación. Respaldar las tres bases con el script existente. Verificar certificados TLS cuando se use el complemento, dependencias, versiones de imágenes y accesos. Probar que una sede puede abrir web y kiosco, consultar cupos y autenticar un perfil de prueba. |
| **Correctivo** | Confirmar impacto y aislar gateway, aplicación, PostgreSQL, broker o cliente. Corregir por versión o configuración y verificar la recuperación. Ante una pérdida de datos, restaurar desde un respaldo verificado y reconciliar cupos, citas y eventos. |
| **Evolutivo** | Versionar cambios de API y contratos de eventos, revisar compatibilidad de React y JavaFX, y planificar migraciones Flyway. Incorporar pruebas de regresión y actualizar paneles y documentación cuando cambie un servicio o flujo. |
| **Predictivo** | Cada semana comparar p95 por ruta, 5xx, presión Hikari, crecimiento de volúmenes, colas y reinicios con su línea base. Abrir una acción con métrica, responsable y fecha cuando se proyecte agotamiento o se repita una degradación. |

## 2. Cronograma y responsables

| Frecuencia | Actividad | Responsable |
| --- | --- | --- |
| **Diaria** | Revisar disponibilidad por sede, alertas, colas y logs recientes. Programar el respaldo completo con un corte de escrituras acordado. Confirmar tres dumps, manifiesto y copia fuera del host. | Operaciones y Soporte |
| **Semanal** | Revisar tendencias y capacidad de disco, pools y broker. Revisar actualizaciones de dependencias e imágenes y preparar cambios con prioridad según exposición e impacto. | Operaciones y Desarrollo |
| **Mensual** | Ensayar la restauración de las tres bases en entorno aislado. Revisar consultas lentas y bloqueos si aparecen señales. Revisar retención, auditoría, permisos y capacidad de almacenamiento. | Responsable de datos, Operaciones y Seguridad |
| **Trimestral** | Revisar capacidad y compatibilidad del host Docker y equipos JavaFX, versiones de plataforma, conectividad por sede y vigencia de certificados. Actualizar en ventana aprobada según hallazgos. | Operaciones y Seguridad |
| **Antes y después de un cambio** | Definir ventana, versión, prueba de retroceso y responsable. Respaldar antes de migrar. Después, ejecutar smoke, comprobar el canal afectado y registrar evidencias. | Desarrollo, Operaciones y Soporte |

## 3. Herramientas

| Herramienta disponible | Uso en mantenimiento |
| --- | --- |
| **PostgreSQL y Flyway** | Revisar conexiones, bloqueos, tamaño y estado de las migraciones. Usar psql o Adminer, este último bajo el perfil opcional de herramientas, con acceso acotado. |
| **Prometheus, Grafana y Alertmanager** | Verificar disponibilidad técnica, códigos HTTP, latencia, uso de recursos y señales del broker. Comprobar aviso y resolución en el canal del equipo cuando esté configurado. |
| **Loki, Alloy y Tempo** | Revisar incidentes con logs y trazas de los servicios. Correlacionar mediante X-Request-ID y, cuando esté disponible, trace_id. |
| **Docker Compose y RabbitMQ Management** | Revisar estado, reinicios, conexiones y DLQ. Confirmar qué componente produjo el fallo antes de reiniciar o reprocesar. |
| **GitHub Actions, k6 y scripts SOA** | Revisar los workflows y artefactos de pruebas. Usar smoke para integración, fault para aislamiento controlado, k6 para catálogo y los scripts de respaldo y restauración para las tres bases. |

## 4. Procedimiento de intervención

1. **Preparar.** Registrar alcance, hora de Lima, sedes afectadas, versión objetivo, riesgos y criterio de reversión. Para un cambio de datos, preparar una copia consistente y comprobar si la versión anterior puede operar con el esquema nuevo. Coordinar la detención de escrituras de clientes y workers si se necesita consistencia entre bases.
2. **Ejecutar.** Validar Compose e identificar los servicios afectados. Aplicar el cambio en la ventana acordada. Para corregir una DLQ, determinar primero por qué falló el mensaje y comprobar la idempotencia antes de reprocesarlo.
3. **Verificar.** Comprobar salud, gateway y paneles. Ejecutar el smoke y una prueba funcional con datos sintéticos del canal cambiado. Comparar códigos, latencia, colas y logs contra la línea base. Confirmar que Soporte puede repetir el flujo desde su punto de acceso.
4. **Recuperar si falla.** Si se pierde un flujo crítico o aumenta el error de forma sostenida tras el cambio, detener el despliegue. Recuperar la versión conocida si es compatible con el esquema. Ante una migración no reversible o pérdida de datos, ensayar restauración en un entorno aislado, verificar integridad y acordar el corte de recuperación con el responsable de datos. Preservar los volúmenes durante el diagnóstico.
5. **Cerrar.** Registrar duración, resultado, evidencia, incidentes y acciones pendientes. Comparar el impacto previsto con lo ocurrido. Comunicar recuperación a los roles de Operaciones, Soporte y Desarrollo.

### Respaldo y restauración

Ejecutar `python scripts/backup-soa.py` desde un entorno con Compose y las tres bases disponibles. Verificar que el respaldo incluye los tres dumps y el manifiesto SHA-256. Guardar una copia protegida fuera del host y comprobar el acceso de recuperación.

En un ensayo controlado, ejecutar `python scripts/restore-check.py RUTA_DEL_RESPALDO`. El script comprueba hashes y restaura en bases temporales. Añadir una verificación funcional de la coherencia entre citas y cupos y reconciliar eventos pendientes. Los dumps cubren PostgreSQL. Definir por separado la recuperación de configuración, secretos y estado del broker. Metas iniciales propuestas: RPO de 24 h y RTO de 4 h, sujetos a aprobación y ensayos.

Aplicar la retención configurada de métricas, logs y trazas y guardar agregados antes del vencimiento. Tratar por separado la retención de la auditoría de aplicación. Usar datos sintéticos en laboratorio y limitar el acceso a respaldos y evidencias.

## 5. Documentación y bitácora

Abrir un registro por actividad en el sistema de seguimiento del equipo. Vincular el cambio, los resultados de pruebas y el incidente relacionado, cuando exista. Registrar datos operativos sin nombres de pacientes, documentos, tokens ni secretos.

| Campo | Información por registrar |
| --- | --- |
| Fecha y hora | Inicio y fin en America/Lima, ventana acordada y duración real. |
| Actividad y responsable | Tipo de mantenimiento, autor, aprobador, ambiente, sedes, servicios y versión o commit. |
| Problema y solución | Síntoma, impacto, causa confirmada, operación aplicada y reversión si se ejecutó. |
| Evidencia y estado | Enlace al workflow o ticket, comprobaciones, estado del respaldo, restauración y validación del flujo. |
| Seguimiento | Acción correctiva o preventiva, responsable, fecha objetivo y verificación posterior. |

### Referencias

- *Plan de mantenimiento*, Universidad Tecnológica del Perú, 2024, pp. 4–6. Referencia para los tipos, cronograma, herramientas y bitácora.
- ProyectoCitasMedicas. Configuración de `docker-compose.yml`, reglas en `infrastructure/prometheus/alerts.yml` y scripts en `scripts/`. Complementan este documento el [plan de monitoreo](monitoring-plan.md), el [plan de pruebas funcionales](functional-test-plan.md) y la [matriz de pruebas](test-matrix/README.md).
