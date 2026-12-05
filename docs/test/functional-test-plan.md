# Plan de pruebas funcionales de MediCitas

**ProyectoCitasMedicas · Arquitectura SOA**  
Versión 1.0 · Diciembre de 2026

## Control documental

| Campo | Registro |
| --- | --- |
| Proyecto y entregable | ProyectoCitasMedicas. Plan de pruebas funcionales. |
| Edición y cambio | 1.0. Emisión inicial, diciembre de 2026. |
| Elaboración y revisión | Equipo del proyecto, con revisión de Desarrollo, QA y Operaciones. |
| Aprobación | Pendiente de la revisión del equipo. Registrar aprobador y fecha al cierre. |
| Distribución | Equipo de Desarrollo y QA, Operaciones y responsables de aceptación de web y kiosco. |

## 1. Introducción

### 1.1 Objeto

Verificar los requisitos de MediCitas con casos reproducibles, criterios de aceptación y evidencia asociada. La [matriz de pruebas](test-matrix/README.md) complementa este plan con priorización por riesgo, validaciones por componente y trazabilidad de RF-01 a RF-36.

### 1.2 Alcance

Incluye el kiosco JavaFX, el backoffice React, Nginx, Core, Reporting, Notification, PostgreSQL y RabbitMQ. Incluye pruebas complementarias de resiliencia, carga, recuperación y observabilidad. Desarrollo mantiene las suites automatizadas, QA coordina los ciclos y Operaciones valida la instalación, el monitoreo y el respaldo. Los responsables de cada canal aprueban la aceptación según su alcance.

**Estado informado.** El equipo reporta que todos los workflows y las pruebas programadas pasan en verde. El ZIP permite verificar las suites y scripts configurados. El identificador de la ejecución, su fecha y los artefactos deben adjuntarse al registro al cerrar cada ciclo. Una marca verde se refiere a la cobertura automatizada indicada. Los pasos adicionales de aceptación conservan su estado pendiente.

## 2. Trazabilidad de casos y requisitos

La tabla de [trazabilidad de requisitos](test-matrix/requirements-traceability.md) marca con X cada relación de caso y requisito. Una relación indica qué requisito se intenta comprobar, incluida la cobertura parcial. CP-19 y CP-20 corresponden a validaciones operativas adicionales.

| Caso | Requisitos vinculados | Caso | Requisitos vinculados |
| --- | --- | --- | --- |
| CP-01 | RF-01, RF-02 | CP-11 | RF-23, RF-24 |
| CP-02 | RF-03 | CP-12 | RF-25, RF-26, RF-27 |
| CP-03 | RF-04, RF-05 | CP-13 | RF-28 |
| CP-04 | RF-06, RF-07, RF-08 | CP-14 | RF-29, RF-30, RF-31 |
| CP-05 | RF-09, RF-10 | CP-15 | RF-33, RF-34, RF-35, RF-36 |
| CP-06 | RF-11, RF-12, RF-13, RF-14 | CP-16 | RF-01, RF-04, RF-05, RF-06, RF-09, RF-10 |
| CP-07 | RF-15, RF-17, RF-18 | CP-17 | RF-33 |
| CP-08 | RF-16 | CP-18 | RF-04, RF-05, RF-21, RF-33 |
| CP-09 | RF-19, RF-20, RF-32 | CP-19 | Validación operativa |
| CP-10 | RF-21, RF-22 | CP-20 | Validación operativa |

## 3. Definición de los casos

El campo «Resultado obtenido» recoge el estado informado para las pruebas configuradas y la evidencia aún necesaria donde aplique.

### CP-01 · Registro e identificación de paciente

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Registro e identificación de paciente. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Datos sintéticos con un documento nuevo y otro existente. |
| **Pasos** | Buscar documento existente. Crear un paciente válido, volver a buscarlo y repetir el alta. Probar documento con formato inválido. |
| **Resultado esperado** | El documento identifica el mismo perfil. El alta duplicada o inválida se rechaza sin crear registros adicionales. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · PatientApiTest |

### CP-02 · Seguro en autoservicio

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Seguro en autoservicio. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Paciente sintético y catálogo de planes. |
| **Pasos** | Asociar aseguradora y plan desde el flujo de paciente. Volver a consultar el perfil y repetir con un plan inválido. |
| **Resultado esperado** | El perfil mantiene el plan válido y la solicitud incorrecta no altera la asociación. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI · PatientApiTest acredita lectura del seguro. Confirmar alta y persistencia en el recorrido completo. |

### CP-03 · Catálogo y disponibilidad

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Catálogo y disponibilidad. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Dos sedes, especialidad activa, cupos libres y bloqueados conocidos. |
| **Pasos** | Consultar catálogo y disponibilidad por sede, especialidad y rango. Cambiar filtros y verificar exclusiones. |
| **Resultado esperado** | Solo aparecen opciones activas y cupos que cumplen los filtros. Los cupos bloqueados o tomados no se ofrecen. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · AvailabilityApiTest y AdminCatalogApiTest. Smoke SOA para catálogo. |

### CP-04 · Reserva e idempotencia

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Reserva e idempotencia. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Dos pacientes, cupos de prueba y claves de idempotencia. |
| **Pasos** | Crear una cita. Repetir la petición con la misma clave. Intentar dos reservas simultáneas del mismo cupo y otra cita del mismo paciente a la misma hora. |
| **Resultado esperado** | Se crea una cita por operación válida. El reintento devuelve la misma cita. Solo una solicitud gana el cupo y se rechaza el horario duplicado. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · AppointmentApiTest y AppointmentServiceTest |

### CP-05 · Reprogramación y anulación en autoservicio

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Reprogramación y anulación en autoservicio. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Cita reservada y segundo cupo de la misma especialidad. |
| **Pasos** | Reprogramar al segundo cupo. Consultar ambos cupos y cancelar la cita. Intentar cancelarla de nuevo. |
| **Resultado esperado** | La reprogramación libera el cupo anterior. La cancelación libera el nuevo. La segunda anulación se rechaza. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · AppointmentApiTest |

### CP-06 · Confirmación, recordatorio y fallo de entrega

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Confirmación, recordatorio y fallo de entrega. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Cita sintética. RabbitMQ disponible. Configuración de simulación según escenario. |
| **Pasos** | Reservar, comprobar programación de confirmación y recordatorio, observar estados y simular un fallo de despacho. Cotejar cita, outbox y consumidor. |
| **Resultado esperado** | Se registran las notificaciones y sus transiciones. Un fallo de mensajería no revierte la cita. Una entrega real requiere evidencia del proveedor. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI · AppointmentApiTest. Notification Service CI · NotificationWorkerTest. Pendiente el recorrido integrado y entrega externa si aplica. |

### CP-07 · Inicio de sesión y permisos

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Inicio de sesión y permisos. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Usuarios sintéticos ADMIN, FRONT_DESK y DOCTOR. Token válido, ausente e inválido de prueba. |
| **Pasos** | Iniciar sesión según rol. Comprobar acceso autorizado y denegado. Consultar ruta protegida sin token, con token expirado y con token inválido. Verificar excepciones de acceso documentadas. |
| **Resultado esperado** | Cada rol accede a sus rutas permitidas. Falta de autenticación devuelve 401 y permisos insuficientes devuelven 403. Revisar la excepción de ADMIN en ventanilla frente a RF-17. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI · AuthServiceTest y SecurityAccessTest. Web CI · Playwright con API simulada. FrontDeskApiTest admite ADMIN en ventanilla. |

### CP-08 · Cierre de sesión y vigencia del token

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Cierre de sesión y vigencia del token. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Backoffice conectado y sesión sintética activa. |
| **Pasos** | Cerrar sesión, abrir una pantalla protegida y probar por separado el token previo mediante una petición de prueba autorizada. |
| **Resultado esperado** | El navegador limpia la sesión y redirige. Para RF-16, la API debería invalidar el token anterior. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | Web CI · auth-and-guards.spec.ts cubre cierre local. AuthController no define un endpoint de cierre en el ZIP. |

### CP-09 · Auditoría operativa y administrativa

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Auditoría operativa y administrativa. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Citas y usuarios sintéticos con acceso ADMIN de auditoría. |
| **Pasos** | Crear, mover y cancelar desde Admisión. Marcar asistencia, modificar un catálogo y revisar el filtro por actor, fechas y acción. Comprobar también eventos de sesión. |
| **Resultado esperado** | Historial y auditoría conservan actor, acción, fecha y entidad cuando corresponde. Filtros y paginado coinciden. Cotejar evidencia de todos los eventos exigidos. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI · AppointmentAuditTest, AdminAuditApiTest y DoctorAgendaApiTest. Confirmar cobertura integral de RF-19 y RF-20, incluidos eventos de sesión. |

### CP-10 · Agenda y asistencia médica

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Agenda y asistencia médica. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Usuarios DOCTOR, citas propias y ajenas y fechas de prueba. |
| **Pasos** | Consultar agenda diaria. Marcar asistencia e inasistencia en dos citas propias. Intentar marcar cita ajena y repetir un registro. |
| **Resultado esperado** | Agenda ordenada y restringida. Transición válida con historial. Se rechazan citas ajenas o ya procesadas. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · DoctorAgendaApiTest. Web CI · doctor-and-admin.spec.ts para vista con API simulada. |

### CP-11 · Paciente y cobertura en ventanilla

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Paciente y cobertura en ventanilla. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Usuario FRONT_DESK, documentos de prueba y coberturas vigentes y no vigentes. |
| **Pasos** | Buscar por documento, registrar paciente nuevo y comprobar duplicado. Consultar coberturas y validar opción de atención particular. |
| **Resultado esperado** | Se recupera el paciente correcto y se evita duplicidad. Solo cobertura activa y vigente habilita atención por seguro. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · FrontDeskApiTest. Web CI · admission-receptionist.spec.ts para búsqueda y opción de alta con API simulada. |

### CP-12 · Ciclo de cita en Admisión

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Ciclo de cita en Admisión. Prueba de despliegue: Sí. |
| **Prerrequisitos** | FRONT_DESK, paciente y dos cupos libres equivalentes. |
| **Pasos** | Reservar con clave de idempotencia, reprogramar y cancelar con motivo. Validar canal, cupos y efectos en datos. |
| **Resultado esperado** | Canal FRONT_DESK, cita consistente, liberación de cupos y anulación con motivo válido. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · FrontDeskApiTest. Recorrido React con API real pendiente de aceptación. |

### CP-13 · Administración de usuarios

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Administración de usuarios. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Usuario ADMIN y médico sintético vinculable. |
| **Pasos** | Listar, crear, editar rol y desactivar. Repetir nombre, probar rol DOCTOR sin vínculo y revisar respuesta. |
| **Resultado esperado** | Validación de duplicados y vínculo médico, desactivación efectiva y respuestas sin contraseña. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · AdminUsersApiTest. Web CI · doctor-and-admin.spec.ts para pantalla con API simulada. |

### CP-14 · Catálogo administrativo y cupos

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Catálogo administrativo y cupos. Prueba de despliegue: Sí. |
| **Prerrequisitos** | ADMIN, sede, consultorio, especialidad y médico de prueba. |
| **Pasos** | Crear o editar médico y especialidad, probar unicidad, generar cupos dos veces y bloquear cupo libre. Intentar bloquear uno reservado. |
| **Resultado esperado** | Médicos y especialidades válidos. Los cupos sin duplicados aparecen en autoservicio y se respeta su estado. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · AdminCatalogApiTest, AdminSlotsApiTest y SlotGenerationServiceTest |

### CP-15 · Consultas y exportación de reportes

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Consultas y exportación de reportes. Prueba de despliegue: Sí. |
| **Prerrequisitos** | ADMIN y conjunto de citas y cupos con totales de control. |
| **Pasos** | Consultar los tres reportes con fecha y filtros disponibles. Comparar totales, tasa y ocupación con el conjunto conocido. Exportar CSV y XLSX por gateway. |
| **Resultado esperado** | Los agregados coinciden, la tasa usa atendidas más inasistencias como base y el CSV conserva filtros. XLSX se verifica como cobertura adicional. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI · ReportApiTest y ReportXlsxApiTest. Reporting Service CI · ReportProjectionTest. API CI/CD · smoke-soa.py. |

### CP-16 · Arranque y recorrido del kiosco instalado

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Arranque y recorrido del kiosco instalado. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Host Windows de referencia, JavaFX, URL de sede y datos sintéticos. |
| **Pasos** | Abrir una instalación del kiosco, recorrer búsqueda, cupos, reserva, reprogramación y anulación contra gateway. |
| **Resultado esperado** | El equipo final navega y completa el recorrido y muestra errores comprensibles si se interrumpe la conexión. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | Desktop CI · BookingSessionTest, ValidationsTest y ApiClientTest. Instalación e interfaz real pendientes. |

### CP-17 · Aislamiento y regreso de Reporting

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Aislamiento y regreso de Reporting. Prueba de despliegue: No. |
| **Prerrequisitos** | Compose de pruebas aislado y sin usuarios reales. |
| **Pasos** | Ejecutar fault-soa.py. El script detiene Reporting, comprueba Core y después restablece Reporting. |
| **Resultado esperado** | El catálogo de Core mantiene 200. Reporting presenta error controlado durante la caída y vuelve a responder al recuperarlo. |
| **Resultado obtenido** | CI verde informado |
| **Evidencia o alcance por verificar** | API CI/CD · scripts/fault-soa.py. Reporting Service CI · CoreCircuitBreakerTest cubre el circuito por separado. |

### CP-18 · Carga de catálogo y requisitos de latencia

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Carga de catálogo y requisitos de latencia. Prueba de despliegue: No. |
| **Prerrequisitos** | Compose aislado. Para aceptación, generar 60 citas de agenda y unas 250 mil para reportes. |
| **Pasos** | Ejecutar k6 de catálogo. Por separado, medir disponibilidad de cupos, agenda y reportes con la carga definida en los RNF. |
| **Resultado esperado** | Catálogo: p95 menor que 3 s, errores menores que 1 % y comprobaciones mayores que 99 %. Validar RNF-04, RNF-14 y RNF-15 con sus propios escenarios. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI/CD · tests/load/smoke.js solo mide sedes y especialidades. Escenarios específicos y de volumen por ejecutar. |

### CP-19 · Respaldo y restauración de tres bases

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Respaldo y restauración de tres bases. Prueba de despliegue: No. |
| **Prerrequisitos** | Compose aislado con las tres bases activas y escrituras detenidas para respaldo consistente. |
| **Pasos** | Generar dumps y manifiesto con backup-soa.py. Restaurar con restore-check.py. En ensayo integral, comprobar consistencia de citas, eventos y tiempos de recuperación. |
| **Resultado esperado** | Se validan los tres hashes y restauraciones temporales. Documentar por separado validación funcional y RPO/RTO observados. |
| **Resultado obtenido** | Parcial · aceptación pendiente |
| **Evidencia o alcance por verificar** | API CI/CD · backup-soa.py y restore-check.py. Recuperación funcional integral y RPO/RTO pendientes. |

### CP-20 · Observabilidad y entrega de una alerta

| Campo | Detalle |
| --- | --- |
| **Descripción y alcance** | Observabilidad y entrega de una alerta. Prueba de despliegue: Sí. |
| **Prerrequisitos** | Stack completo y canal de Alertmanager habilitado en ambiente de pruebas. |
| **Pasos** | Verificar Targets, paneles, logs y trazas. Provocar caída controlada y comprobar detección, aviso, recuperación y resolución. |
| **Resultado esperado** | Se ve la señal por servicio, se puede correlacionar la petición y el responsable recibe la alerta y su resolución. |
| **Resultado obtenido** | Pendiente de aceptación |
| **Evidencia o alcance por verificar** | API CI/CD omite el stack de monitoreo y ejecuta smoke con CHECK_PROMETHEUS=false. Ver plan de monitoreo. |

## 4. Estrategia de ejecución de pruebas

| Ciclo y orden | Actividad y condición de cierre |
| --- | --- |
| **C1 · CI por componente** | API, Notification, Reporting y Desktop ejecutan suites Maven. Web ejecuta lint, tipos, ejecución con cobertura, build y Playwright con API simulada. Revisar etapas y artefactos según workflow. |
| **C2 · Integración SOA** | Levantar Compose de pruebas. Ejecutar smoke por gateway y casos de API con datos sintéticos, verificando estados persistidos. Probar fallos controlados cuando corresponda. |
| **C3 · Aceptación y despliegue** | Validar en ambiente representativo web con API real, kiosco instalado, datos por rol y alertas del stack completo. Ejecutar los casos con marca de despliegue y documentar excepciones. |
| **C4 · Pruebas operativas** | En entorno aislado ejecutar aislamiento, carga, respaldo y restauración. Completar aceptación según la carga, entrega de avisos y objetivos de recuperación aplicables. |

Orden en ejecución representativa: autenticar y preparar roles y catálogos, validar paciente y disponibilidad, reservar, reprogramar y cancelar, completar agenda, auditoría, notificaciones y reportes, y ejecutar al final las pruebas disruptivas. En los casos que requieren citas en estados distintos, restablecer datos o usar citas de prueba independientes. La tabla de [casos y ciclos](test-matrix/cases-and-cycles.md) identifica la participación por ciclo.

**Entrada.** Commit y ambiente identificados, servicios esperados saludables, usuarios de cada rol, datos sintéticos y evidencia de partida. Para pruebas CI/CD, guardar el vínculo a GitHub Actions, el job y el artefacto si se publicó. El workflow histórico puede registrar resultados por etapa, por lo que se debe comprobar el informe de cada etapa.

**Salida.** CI en verde en el commit evaluado, recorridos P1 aprobados en el entorno previsto, evidencia de los casos de despliegue y defectos críticos o altos resueltos o evaluados expresamente por el responsable. Repetir el caso corregido y su flujo relacionado. Estados de aceptación: aprobado, fallido, bloqueado o pendiente.

## 5. Anexos

### A. Registro mínimo de ejecución

| Campo | Contenido |
| --- | --- |
| Identificación | ID de caso, ciclo, fecha y hora, ejecutor, ambiente y versión o SHA. |
| Evidencia | Enlace a GitHub Actions, artefacto o evidencia saneada, resultado observado y diferencia respecto de lo esperado. |
| Seguimiento | Estado, incidencia, severidad, responsable, repetición y aprobación. |

### B. Límites de cobertura que afectan la aceptación

- Los casos Playwright del ZIP simulan la API. La aceptación de React con servicios en ejecución y el recorrido del kiosco instalado tienen su propia evidencia.
- El API CI/CD ejecuta smoke, aislamiento de Reporting, k6 de catálogo y restauración de las tres bases. El stack de monitoreo se omite en ese workflow y su smoke usa CHECK_PROMETHEUS=false.
- Para RF-16, se observó cierre local del navegador. Debe corroborarse la invalidación del JWT en servidor. Para RF-17, el test de ventanilla admite ADMIN, mientras el requisito reserva la ruta al rol FRONT_DESK. QA debe acordar la regla esperada con el responsable funcional.
- Para RF-11 a RF-14, la simulación verifica lógica y estados de despacho. Una entrega efectiva requiere comprobar el proveedor y la recepción cuando esa integración exista.

## 6. Glosario

| Término | Significado |
| --- | --- |
| CI/CD | Integración continua y automatización de verificación o entrega. |
| CP, RF y RNF | Caso de prueba, requisito funcional y requisito no funcional. |
| Smoke | Comprobación breve de que los servicios y rutas principales responden. |
| E2E | Recorrido de extremo a extremo. En los casos Playwright incluidos, el navegador usa una API simulada. |
| Outbox y DLQ | Registro de eventos pendientes de publicar y cola de mensajes que agotaron o no superaron el procesamiento. |
| Idempotencia | Un reintento con la misma clave conserva el efecto de la operación original. |

## 7. Bibliografía y referencias

| Ref. | Fuente |
| --- | --- |
| R1 | Modelo_Plan_Pruebas_Funcionales.doc, secciones 1–7. Plantilla facilitada. |
| R2 | Semana 13 - Excel - Plantilla para aplicar pruebas.xlsx. Priorización y validaciones de captura y funcionalidad. |
| R3 | ProyectoCitasMedicas, docs/requirements/requirements-specification.md y backoffice-requirements-specification.md. |
| R4 | ProyectoCitasMedicas, .github/workflows/ y pruebas en api/, desktop/, web/ y services/. |
| R5 | ProyectoCitasMedicas, scripts/smoke-soa.py, fault-soa.py, backup-soa.py, restore-check.py y tests/load/smoke.js. |
| R6 | [Plan de monitoreo](monitoring-plan.md) y [plan de mantenimiento](maintenance-plan.md) de MediCitas. |
