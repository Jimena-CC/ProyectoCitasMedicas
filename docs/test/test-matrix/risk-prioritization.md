# Priorización de pruebas por riesgo

[Volver al índice de la matriz](README.md)

**Alto** para impacto en citas, seguridad o recuperación. **Medio** para degradación funcional. **Bajo** para problemas de claridad sin interrupción del flujo. Consulta la evidencia en [casos y ciclos](cases-and-cycles.md).

| Tipo de prueba | Requisito a probar | Factor de riesgo | Descripción del riesgo | Factor operacional | Comprobación | Prioridad | Casos |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Funcional | RF-06 a RF-10 · ciclo de citas | Doble reserva o cupo bloqueado | Dos solicitudes coinciden o una corrección altera el estado del cupo. | Kiosco y Core | Reservar en paralelo y confirmar idempotencia, reapertura del cupo y cancelación. | Alto | CP-04, CP-05 |
| Funcional | RF-01 y RF-23 · identificación | Duplicidad de paciente | Un error en formato o unicidad crea perfiles duplicados. | Paciente y Admisión | Buscar por documento, registrar y repetir alta con la misma identificación. | Alto | CP-01, CP-11 |
| Funcional | RF-15 a RF-20 · sesión y auditoría | Acceso fuera del rol o pérdida del rastro | Acciones de pacientes o personal quedan accesibles o sin atribución. | Roles web y API | Comprobar 401/403, cierre de sesión, rol de ventanilla y registro de auditoría. | Alto | CP-07 a CP-09 |
| Funcional | RF-11 a RF-14 · avisos | Notificación retenida o duplicada | Fallo del worker o del callback sin conciliación del estado. | RabbitMQ y Notification | Simular fallo, contrastar cita, estado, outbox, reintentos y DLQ. | Alto | CP-06 |
| Funcional | RF-21 a RF-27 · atención | Agenda o cita de otro médico o paciente | El flujo opera sobre una ficha que no corresponde. | Médico y Admisión | Usar perfiles distintos y revisar agenda, cobertura e historial de la cita. | Alto | CP-10 a CP-12 |
| Desempeño | RNF-04 y RNF-14 · cupos y agenda | Demora del flujo transaccional | Latencia de consulta limita el acceso en la sede. | Gateway, Core y DB | Medir 3 s para cupos y menos de 2 s con agenda de hasta 60 citas. | Alto | CP-18 |
| Configuración | RNF-05, RNF-18 · clientes y red | Servicio inaccesible desde el puesto | URL, TLS o ambiente incorrectos, o falla en la instalación. | Navegador y host JavaFX | Validar URL de sede, SPA con API real, inicio de sesión y kiosco instalado. | Alto | CP-07, CP-16, CP-20 |
| Configuración | Recuperación de datos | Respaldo no recuperable | Faltan dumps, integridad o consistencia entre bases. | PostgreSQL y Operaciones | Verificar los tres hashes y restaurar en bases de prueba. Conciliar citas y eventos. | Alto | CP-19 |
| Volumen | RF-33 a RF-36, RNF-15 · reportes | Proyección tardía o totales imprecisos | Consultas y exportación se degradan al crecer la base. | Reporting y su base | Contrastar agregados y exportaciones. Medir con 12 meses y unas 250 mil citas. | Medio | CP-15, CP-17, CP-18 |
| Desempeño | Catálogo por gateway | Saturación bajo tráfico de lectura | Aumento de latencia o errores incluso en consultas sencillas. | Nginx y Core | Ejecutar el escenario k6 de sedes y especialidades con los umbrales del script. | Medio | CP-18 |
| Funcional | RNF-06 y RNF-16 · textos | Error difícil de interpretar | El usuario no entiende qué debe corregir. | Pantallas web y kiosco | Revisar mensajes con datos sintéticos en flujos de error y validación. | Bajo | CP-07, CP-16 |
