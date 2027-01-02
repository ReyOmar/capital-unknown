# Progreso

**Día actual y último completado** — 26. **Próximo pendiente** — 27, únicamente por solicitud expresa.

| Sesión | Estado | Evidencia |
| --- | --- | --- |
| 01 | Completada | [Registro técnico](daily/day-01.md) |
| 02 | Completada | [Registro técnico](daily/day-02.md) |
| 03 | Completada | [Registro técnico](daily/day-03.md) |
| 04 | Completada | [Registro técnico](daily/day-04.md) |
| 05 | Completada | [Registro técnico](daily/day-05.md) |
| 06 | Completada | [Registro técnico](daily/day-06.md) |
| 07 | Completada localmente | [Registro técnico](daily/day-07.md) |
| 08 | Completada localmente | [Registro técnico](daily/day-08.md) |
| 09 | Completada localmente | [Registro técnico](daily/day-09.md) |
| 10 | Completada localmente | [Registro técnico](daily/day-10.md) |
| 11 | Completada localmente | [Registro técnico](daily/day-11.md) |
| 12 | Completada localmente | [Registro técnico](daily/day-12.md) |
| 13 | Completada localmente | [Registro técnico](daily/day-13.md) |
| 14 | Completada localmente | [Registro técnico](daily/day-14.md) |
| 15 | Completada localmente | [Registro técnico](daily/day-15.md) |
| 16 | Completada localmente | [Registro técnico](daily/day-16.md) |
| 17 | Completada localmente | [Registro técnico](daily/day-17.md) |
| 18 | Completada localmente | [Registro técnico](daily/day-18.md) |
| 19 | Completada localmente | [Registro técnico](daily/day-19.md) |
| 20 | Completada localmente | [Registro técnico](daily/day-20.md) |
| 21 | Completada localmente | [Registro técnico](daily/day-21.md) |
| 22 | Completada localmente | [Registro técnico](daily/day-22.md) |
| 23 | Completada localmente | [Registro técnico](daily/day-23.md) |
| 24 | Completada localmente | [Auditoría y pruebas](daily/day-24.md) |
| 25 | Completada localmente | [Pruebas de extremo a extremo](daily/day-25.md) |
| 26 | Completada localmente | [Seguridad y privacidad](daily/day-26.md) |
| 27–30 | Todas pendientes | [Plan por día](roadmap.md) |

## Resultado acumulado

- Día 08 — Acceso con sesión de servidor, perfil propio, rutas privadas y cierre de sesión.
- Día 09 — Modelo de cuentas en COP con apertura fija, deuda firmada, renombrado, archivo y control de versión.
- Día 10 — API de cuentas con PostgreSQL, idempotencia, aislamiento por titular y control de concurrencia.
- Día 11 — Interfaz de cuentas activas y archivadas, creación, edición y confirmación de archivo con teclado.
- Día 12 — Catálogo por titular, versiones históricas y asociación de una categoría y varias etiquetas por revisión.
- Día 13 — Ingresos y gastos por API, historial de revisiones, filtros, corrección, anulación y saldo derivado.
- Día 14 — Registro rápido, búsqueda paginada, filtros, historial, edición y anulación en Angular.
- Día 15 — Transferencias internas y pagos con revisión, reintentos, anulación conjunta y verificación del MVP.
- Día 16 — Resumen financiero por titular, saldos actuales, resultados del mes local y últimos movimientos vigentes.
- Día 17 — Informes con filtros mensuales, comparación de periodos y distribución de gastos sin duplicar totales.
- Día 18 — Creación, consulta y edición de límites mensuales por categoría de gasto o etiqueta con revisiones y control de concurrencia.
- Día 19 — Consumo de presupuestos, alertas configurables y comparación mensual.
- Día 20 — Metas con aportes, retiros y proyecciones. Disponible ajustado por reservas.
- Día 21 — Programación de ingresos y gastos, pausa y confirmación única por fecha.
- Día 22 — Intercambio CSV con revisión y confirmación de filas, exportación protegida y evaluación de v0.2.0.
- Día 23 — Preferencias de accesibilidad por perfil y privacidad de importes en las vistas financieras.
- Día 24 — [Auditoría de accesibilidad](daily/day-24.md) con correcciones de salto, foco, formularios y contraste. Quedan verificaciones manuales en la matriz.
- Día 25 — Seis casos de Playwright y 18 comprobaciones de axe con perfiles sintéticos, en escritorio y móvil emulado. [Recorridos y evidencia](daily/day-25.md).
- Día 26 — Pruebas de aislamiento, origen y errores sin datos privados. [Protección de datos y riesgos pendientes](../security/privacy.md).
- Implementado — [interfaz Angular](../../frontend/README.md) con navegación y temas, [backend reactivo](../../backend/README.md) con filtros HTTP, [PostgreSQL y migraciones](../../infrastructure/README.md). Se han definido [requisitos](../requirements/functional.md), [arquitectura](../architecture/overview.md) y [contratos](../api/README.md).
- Decisiones — MVP manual en COP hasta transferencias, instrucciones persistentes y planificación local. Ver [alcance](../product/scope.md).
- Validaciones — [CI y controles de calidad](../testing/quality.md) verificados localmente. Se comprobó persistencia tras recrear el contenedor, readiness R2DBC, permisos y migraciones V1 a V12. También compilación Angular, 50 pruebas de interfaz y [matriz de accesibilidad](../accessibility/matrix.md). También compilación del Wrapper, arquitectura, 84 pruebas de Java, PIT y arranque del JAR desde copia limpia. OpenAPI, ejemplos JSON, sintaxis Mermaid, correspondencia de 20 historias con requisitos y 40 escenarios previstos, recálculo de seis estados financieros, enlaces relativos, estructura de las 30 sesiones, exclusiones de Git y revisión del diff.
- Bloqueos y deuda técnica — sin bloqueos abiertos. Reforzar pruebas de mutación del adaptador PostgreSQL. Revisar avisos de Gradle, agentes Java y exportación de informes antes de actualizar herramientas.
- Historial — base `b42d83f`, convenciones `e3d3b18`. Planificación en `1cdf691` y requisitos en `9a279a7`. Diseño en `1dbde6c` y backend en `4c54643`. Interfaz en `c3df014` e infraestructura en `8c3a30e`. Consultar los diarios para ubicar los cierres.

## Siguiente paso

Día 27 pendiente de solicitud. El objetivo será evaluar observabilidad y rendimiento.
