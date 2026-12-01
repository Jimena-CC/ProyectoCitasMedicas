# Cierre de implementación SOA — etapas 5 y 6

## Arranque normal
Conservar `.env` de etapa 4 y volúmenes. `docker compose config --quiet` y `docker compose up -d --build --wait --wait-timeout 300`. Reiniciar Prometheus y Grafana para recargar configuraciones. Ejecutar `python scripts/smoke-soa.py`.

## Resiliencia
Reporting → Core: timeout de conexión de 3 s, lectura de 10 s, Resilience4j con ventana 10, mínimo 5 llamadas, 50% de fallos, 30 s abierto, dos pruebas half-open. Los 4xx no abren el circuito. No se devuelven datos antiguos sin revalidar permisos. No se reintentan mutaciones HTTP. Se conservan los mecanismos Outbox y DLQ previos. Gauge 0 cerrado, 1 abierto, 2 semiabierto; alerta y dashboard de resiliencia. `python scripts/fault-soa.py` detiene temporalmente Reporting (solo entorno de pruebas).

## Carga y contenedores
`docker compose -f docker-compose.yml -f docker-compose.load.yml --profile load run --rm k6` prueba GET públicos, sin crear datos. Umbrales de desarrollo: p95 < 3 s, fallos < 1%. Variables opcionales K6_VUS y K6_DURATION. Para cAdvisor: `docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d`; requiere acceso privilegiado al host Linux, puede fallar en Docker Desktop/WSL2 o no exponer etiquetas. No se activa por defecto. Para volver: `docker compose -f docker-compose.yml -f docker-compose.monitoring.yml stop cadvisor` y `docker compose up -d prometheus`.

## Backups
Python 3.11+; `python scripts/backup-soa.py` crea dumps y manifiesto SHA256. `python scripts/restore-check.py backups/<fecha>` restaura cada dump en una base temporal y la elimina; no sobrescribe bases activas. Para una copia coherente entre servicios, detener escrituras y drenar colas/outbox antes de capturar. No incluye volúmenes de RabbitMQ/Grafana ni archivos externos. Proteger/cifrar copias, limitar permisos y copiar fuera del host; planificar backups y restauraciones de broker por separado. No subir backups al repositorio.

## Seguridad y entrega
No-new-privileges en servicios de negocio, gateway y bases. Grafana sin acceso anónimo. Puertos publicados limitados a loopback. TLS opcional: colocar certificado y llave válidos en `secrets/tls/fullchain.pem` y `secrets/tls/privkey.pem`, ejecutar `docker compose -f docker-compose.yml -f docker-compose.tls.yml up -d gateway`; HTTPS local 3443, HTTP local anterior se conserva para compatibilidad. No habilitar HTTP público. Revisar orígenes CORS y clientes si cambian de origen. No hay certificados ni secretos reales incluidos. Cambiar credenciales, desactivar demo, provisionar usuarios reales, proteger endpoints de kiosco y datos personales antes de producción. Alloy conserva socket Docker privilegiado; cAdvisor solo para desarrollo. No desplegar datos clínicos reales en este stack sin revisión de seguridad, privacidad, disponibilidad y retención.

CI existente ampliado con pruebas de los tres proyectos Java, smoke, aislamiento, carga y restauración. Workflow manual de empaquetado de imágenes etiquetadas por commit; no publica ni despliega automáticamente. El despliegue a producción requiere destino, registro, secretos y autorización reales.

## Validación pendiente
Ejecutar Maven, Docker Compose, CI y pruebas de carga/fallos en host real. La arquitectura implementada no equivale a certificación ni aprobación de producción.
