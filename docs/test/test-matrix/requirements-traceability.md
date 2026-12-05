# Trazabilidad de casos a requisitos funcionales

[Volver al índice de la matriz](README.md)

Cada **X** relaciona el caso con un requisito. Cada bloque muestra los casos vinculados al rango de requisitos indicado. CP-19 y CP-20 son verificaciones operativas sin RF asociado. Para revisar la cobertura parcial, consulta [casos y ciclos](cases-and-cycles.md).

Fuentes del catálogo: [requisitos de Fase 1](../requirements/requirements-specification.md) y [requisitos de backoffice](../requirements/backoffice-requirements-specification.md).

## RF-01 a RF-12

| Caso | Escenario | RF-01 | RF-02 | RF-03 | RF-04 | RF-05 | RF-06 | RF-07 | RF-08 | RF-09 | RF-10 | RF-11 | RF-12 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| CP-01 | Registro e identificación de paciente | X | X |  |  |  |  |  |  |  |  |  |  |
| CP-02 | Seguro en autoservicio |  |  | X |  |  |  |  |  |  |  |  |  |
| CP-03 | Catálogo y disponibilidad |  |  |  | X | X |  |  |  |  |  |  |  |
| CP-04 | Reserva e idempotencia |  |  |  |  |  | X | X | X |  |  |  |  |
| CP-05 | Reprogramación y anulación en autoservicio |  |  |  |  |  |  |  |  | X | X |  |  |
| CP-06 | Confirmación, recordatorio y fallo de entrega |  |  |  |  |  |  |  |  |  |  | X | X |
| CP-16 | Arranque y recorrido del kiosco instalado | X |  |  | X | X | X |  |  | X | X |  |  |
| CP-18 | Carga de catálogo y requisitos de latencia |  |  |  | X | X |  |  |  |  |  |  |  |

## RF-13 a RF-24

| Caso | Escenario | RF-13 | RF-14 | RF-15 | RF-16 | RF-17 | RF-18 | RF-19 | RF-20 | RF-21 | RF-22 | RF-23 | RF-24 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| CP-06 | Confirmación, recordatorio y fallo de entrega | X | X |  |  |  |  |  |  |  |  |  |  |
| CP-07 | Inicio de sesión y permisos |  |  | X |  | X | X |  |  |  |  |  |  |
| CP-08 | Cierre de sesión y vigencia del token |  |  |  | X |  |  |  |  |  |  |  |  |
| CP-09 | Auditoría operativa y administrativa |  |  |  |  |  |  | X | X |  |  |  |  |
| CP-10 | Agenda y asistencia médica |  |  |  |  |  |  |  |  | X | X |  |  |
| CP-11 | Paciente y cobertura en ventanilla |  |  |  |  |  |  |  |  |  |  | X | X |
| CP-18 | Carga de catálogo y requisitos de latencia |  |  |  |  |  |  |  |  | X |  |  |  |

## RF-25 a RF-36

| Caso | Escenario | RF-25 | RF-26 | RF-27 | RF-28 | RF-29 | RF-30 | RF-31 | RF-32 | RF-33 | RF-34 | RF-35 | RF-36 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| CP-09 | Auditoría operativa y administrativa |  |  |  |  |  |  |  | X |  |  |  |  |
| CP-12 | Ciclo de cita en Admisión | X | X | X |  |  |  |  |  |  |  |  |  |
| CP-13 | Administración de usuarios |  |  |  | X |  |  |  |  |  |  |  |  |
| CP-14 | Catálogo administrativo y cupos |  |  |  |  | X | X | X |  |  |  |  |  |
| CP-15 | Consultas y exportación de reportes |  |  |  |  |  |  |  |  | X | X | X | X |
| CP-17 | Aislamiento y regreso de Reporting |  |  |  |  |  |  |  |  | X |  |  |  |
| CP-18 | Carga de catálogo y requisitos de latencia |  |  |  |  |  |  |  |  | X |  |  |  |

## Catálogo de requisitos

| Código | Requisito del proyecto |
| --- | --- |
| RF-01 | Registro de paciente |
| RF-02 | Identificación del paciente |
| RF-03 | Asociación de aseguradora |
| RF-04 | Consulta de especialidades disponibles |
| RF-05 | Consulta de disponibilidad de citas |
| RF-06 | Reserva de cita mediante formulario |
| RF-07 | Bloqueo de cupos concurrentes |
| RF-08 | Prevención de citas duplicadas en el mismo horario |
| RF-09 | Reprogramación de cita por el paciente |
| RF-10 | Anulación de cita por el paciente |
| RF-11 | Confirmación automática de reserva |
| RF-12 | Recordatorios automáticos previos a la cita |
| RF-13 | Trazabilidad del estado de notificaciones |
| RF-14 | Manejo de fallos del servicio de mensajería |
| RF-15 | Inicio de sesión |
| RF-16 | Cierre de sesión |
| RF-17 | Control de acceso por rol |
| RF-18 | Bloqueo de endpoints internos |
| RF-19 | Auditoría de citas |
| RF-20 | Auditoría de cambios administrativos |
| RF-21 | Consulta de agenda del día |
| RF-22 | Registro de asistencia e inasistencia |
| RF-23 | Búsqueda y registro de paciente en ventanilla |
| RF-24 | Validación de aseguradora |
| RF-25 | Agendamiento en ventanilla |
| RF-26 | Reprogramación en ventanilla |
| RF-27 | Anulación en ventanilla |
| RF-28 | Gestión de usuarios |
| RF-29 | Gestión de médicos |
| RF-30 | Gestión de especialidades |
| RF-31 | Gestión de agendas y horarios |
| RF-32 | Consulta de auditoría |
| RF-33 | Reporte de citas por estado |
| RF-34 | Tasa de inasistencia |
| RF-35 | Ocupación por especialidad |
| RF-36 | Exportación de reportes |
