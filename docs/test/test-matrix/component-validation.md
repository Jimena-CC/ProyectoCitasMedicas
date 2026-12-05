# Matriz de validación por componente

[Volver al índice de la matriz](README.md)

La numeración corresponde a los [criterios de validación](validation-criteria.md). **Sí** indica una prueba asociada con CI verde informado. **P** indica pendiente. **No** indica un fallo constatado. **NA** indica que el criterio no aplica. Los casos y sus fuentes figuran en [casos y ciclos](cases-and-cycles.md).

## Validación de captura

| # | Componente o elemento | Casos | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Alta e identificación de paciente | CP-01, CP-11 | Sí | P | NA | P | Sí | NA | P | P | P | NA | NA | P | P | P |
| 2 | Cobertura y aseguradora | CP-02, CP-11 | P | P | Sí | NA | NA | NA | P | Sí | P | P | P | P | P | P |
| 3 | Catálogo de sedes, especialidades y cupos | CP-03 | NA | P | NA | NA | NA | Sí | P | NA | P | P | P | P | P | P |
| 4 | Reserva, reprogramación y anulación | CP-04, CP-05, CP-12 | Sí | P | NA | NA | P | P | P | P | P | P | P | P | P | P |
| 5 | Sesión y control de acceso | CP-07, CP-08 | Sí | NA | Sí | P | P | NA | P | P | Sí | NA | NA | P | P | P |
| 6 | Agenda y asistencia médica | CP-10 | NA | P | Sí | NA | Sí | P | P | P | P | Sí | P | P | P | P |
| 7 | Usuarios administrativos | CP-13 | P | P | Sí | Sí | P | NA | P | P | P | P | P | P | P | P |
| 8 | Médicos, especialidades y cupos | CP-14 | Sí | P | Sí | P | P | Sí | P | P | P | P | P | P | P | P |
| 9 | Reportes y exportación | CP-15 | NA | NA | Sí | NA | Sí | Sí | P | P | P | P | P | P | P | P |
| 10 | Auditoría de citas y cambios | CP-09 | NA | NA | Sí | NA | P | Sí | P | NA | P | P | P | P | P | P |
| 11 | Kiosco en equipo de sede | CP-16 | P | P | NA | P | P | P | P | P | P | P | P | P | P | P |

## Validación de funcionalidad

| # | Componente o elemento | Casos | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Alta e identificación de paciente | CP-01, CP-11 | NA | NA | Sí | Sí | NA | NA | NA | NA | NA |
| 2 | Cobertura y aseguradora | CP-02, CP-11 | P | NA | NA | NA | Sí | Sí | NA | NA | NA |
| 3 | Catálogo de sedes, especialidades y cupos | CP-03 | NA | Sí | NA | NA | NA | Sí | NA | NA | NA |
| 4 | Reserva, reprogramación y anulación | CP-04, CP-05, CP-12 | P | NA | Sí | Sí | Sí | NA | P | NA | NA |
| 5 | Sesión y control de acceso | CP-07, CP-08 | Sí | NA | NA | NA | NA | NA | NA | NA | NA |
| 6 | Agenda y asistencia médica | CP-10 | Sí | Sí | NA | NA | Sí | NA | NA | NA | NA |
| 7 | Usuarios administrativos | CP-13 | Sí | Sí | Sí | Sí | Sí | P | NA | NA | NA |
| 8 | Médicos, especialidades y cupos | CP-14 | Sí | P | Sí | Sí | Sí | NA | NA | NA | NA |
| 9 | Reportes y exportación | CP-15 | Sí | Sí | NA | NA | NA | Sí | NA | NA | Sí |
| 10 | Auditoría de citas y cambios | CP-09 | Sí | Sí | NA | NA | NA | Sí | NA | NA | NA |
| 11 | Kiosco en equipo de sede | CP-16 | NA | P | P | P | P | NA | P | NA | NA |
