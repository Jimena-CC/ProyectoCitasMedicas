# Casos, ciclos y evidencia

[Volver al índice de la matriz](README.md)

| Ciclo | Alcance |
| --- | --- |
| C1 | Integración continua por componente. |
| C2 | Integración SOA. |
| C3 | Aceptación y despliegue. |
| C4 | Pruebas operativas. |

El verde fue informado por el equipo. La descripción y los resultados esperados están en el [plan de pruebas funcionales](../functional-test-plan.md). La última columna queda disponible para enlazar la ejecución y sus artefactos.

| Caso | Escenario | Despliegue | C1 | C2 | C3 | C4 | Resultado informado | Evidencia o pendiente | Enlace de ejecución |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| CP-01 | Registro e identificación de paciente | Sí | X | X | X |  | CI verde informado | API CI · PatientApiTest |  |
| CP-02 | Seguro en autoservicio | Sí |  | X | X |  | Parcial · aceptación pendiente | API CI · PatientApiTest acredita lectura del seguro. Confirmar alta y persistencia en el recorrido completo. |  |
| CP-03 | Catálogo y disponibilidad | Sí |  | X | X | X | CI verde informado | API CI · AvailabilityApiTest y AdminCatalogApiTest. Smoke SOA para catálogo. |  |
| CP-04 | Reserva e idempotencia | Sí | X | X | X |  | CI verde informado | API CI · AppointmentApiTest y AppointmentServiceTest |  |
| CP-05 | Reprogramación y anulación en autoservicio | Sí |  | X | X |  | CI verde informado | API CI · AppointmentApiTest |  |
| CP-06 | Confirmación, recordatorio y fallo de entrega | Sí | X | X | X | X | Parcial · aceptación pendiente | API CI · AppointmentApiTest. Notification Service CI · NotificationWorkerTest. Pendiente el recorrido integrado y entrega externa si aplica. |  |
| CP-07 | Inicio de sesión y permisos | Sí | X | X | X |  | Parcial · aceptación pendiente | API CI · AuthServiceTest y SecurityAccessTest. Web CI · Playwright con API simulada. FrontDeskApiTest admite ADMIN en ventanilla. |  |
| CP-08 | Cierre de sesión y vigencia del token | Sí | X |  | X |  | Parcial · aceptación pendiente | Web CI · auth-and-guards.spec.ts cubre cierre local. AuthController no define un endpoint de cierre en el ZIP. |  |
| CP-09 | Auditoría operativa y administrativa | Sí |  | X | X |  | Parcial · aceptación pendiente | API CI · AppointmentAuditTest, AdminAuditApiTest y DoctorAgendaApiTest. Confirmar cobertura integral de RF-19 y RF-20, incluidos eventos de sesión. |  |
| CP-10 | Agenda y asistencia médica | Sí | X | X | X |  | CI verde informado | API CI · DoctorAgendaApiTest. Web CI · doctor-and-admin.spec.ts para vista con API simulada. |  |
| CP-11 | Paciente y cobertura en ventanilla | Sí | X | X | X |  | CI verde informado | API CI · FrontDeskApiTest. Web CI · admission-receptionist.spec.ts para búsqueda y opción de alta con API simulada. |  |
| CP-12 | Ciclo de cita en Admisión | Sí |  | X | X |  | CI verde informado | API CI · FrontDeskApiTest. Recorrido React con API real pendiente de aceptación. |  |
| CP-13 | Administración de usuarios | Sí |  | X | X |  | CI verde informado | API CI · AdminUsersApiTest. Web CI · doctor-and-admin.spec.ts para pantalla con API simulada. |  |
| CP-14 | Catálogo administrativo y cupos | Sí |  | X | X |  | CI verde informado | API CI · AdminCatalogApiTest, AdminSlotsApiTest y SlotGenerationServiceTest |  |
| CP-15 | Consultas y exportación de reportes | Sí | X | X | X |  | CI verde informado | API CI · ReportApiTest y ReportXlsxApiTest. Reporting Service CI · ReportProjectionTest. API CI/CD · smoke-soa.py. |  |
| CP-16 | Arranque y recorrido del kiosco instalado | Sí | X |  | X |  | Parcial · aceptación pendiente | Desktop CI · BookingSessionTest, ValidationsTest y ApiClientTest. Instalación e interfaz real pendientes. |  |
| CP-17 | Aislamiento y regreso de Reporting | No |  | X |  | X | CI verde informado | API CI/CD · scripts/fault-soa.py. Reporting Service CI · CoreCircuitBreakerTest cubre el circuito por separado. |  |
| CP-18 | Carga de catálogo y requisitos de latencia | No |  |  |  | X | Parcial · aceptación pendiente | API CI/CD · tests/load/smoke.js solo mide sedes y especialidades. Escenarios específicos y de volumen por ejecutar. |  |
| CP-19 | Respaldo y restauración de tres bases | No |  |  |  | X | Parcial · aceptación pendiente | API CI/CD · backup-soa.py y restore-check.py. Recuperación funcional integral y RPO/RTO pendientes. |  |
| CP-20 | Observabilidad y entrega de una alerta | Sí |  |  | X | X | Pendiente de aceptación | API CI/CD omite el stack de monitoreo y ejecuta smoke con CHECK_PROMETHEUS=false. Ver plan de monitoreo. |  |
