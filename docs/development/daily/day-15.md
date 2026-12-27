# Día 15 — Transferencias y preparación de v0.1.0

Inicio en 55e5953. Revisión de CU-07 y del [alcance del MVP](../../product/scope.md). Candidata para evaluación local con datos sintéticos. No se publicó una versión ni se creó una etiqueta.

## Decisiones

La [ADR-003](../../adr/003-consistency.md) se aplica en [MovementUseCases](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/movement/MovementUseCases.java). Cada intención bloquea la fila del titular antes de leer el comprobante y validar ambas cuentas. Esto limita el paralelismo de las escrituras de ese titular y evita que dos pagos aprueben la misma deuda disponible.

[V6](../../../backend/applications/app-service/src/main/resources/db/migration/V6__transfers.sql) incorpora un destino del mismo titular y mantiene obligatoria la clasificación de ingresos y gastos. Un solo movimiento TRANSFER produce dos efectos opuestos. Dos apuntes independientes exigirían coordinar versiones y anulaciones. El catálogo queda fuera de la transferencia. Se puede consultar desde ambos lados y anular tras archivar una cuenta.

## Revisión del MVP

| Requisitos | Evidencia |
| --- | --- |
| RF-001 a RF-004 | Sesión, aislamiento, cuentas y catálogo cubiertos en [pruebas de integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) y diarios de los días 08 a 12. |
| RF-005 a RF-009 | Se repitió en Chrome el [recorrido del Día 14](day-14.md) con registro rápido, etiqueta, búsqueda, corrección, anulación, historial e ingreso. |
| RF-010 y RF-011 | Dos envíos simultáneos de 30 sobre 80 y 0 producen una referencia con saldos 50 y 30. Al anular queda 80 y 0. Dos pagos de 30 con claves distintas contra deuda 40 producen un éxito y un rechazo. |
| RF-012 | [Teclado, foco y axe](../../accessibility/matrix.md). Quedan pendientes zoom y lector reales. |

En la prueba de fallo se impone una restricción temporal en PostgreSQL de pruebas que rechaza la revisión después de insertar la cabecera. Se comprueba que no queda cabecera ni cambios de saldo y se reutiliza la clave. El ejemplo del README verifica un gasto de 20 000 sobre 100 000 y una transferencia de 30 000. Los saldos 50 000 y 30 000 conservan el patrimonio de 80 000 y el gasto de 20 000.

## Reproducción

- Con Docker y JDK 21, desde backend ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. Desde la raíz ejecutar `./scripts/database.ps1 Verify` y después `./scripts/database.ps1 Down`. Se comprobaron permisos, salud y persistencia de V6 tras reiniciar PostgreSQL.
- En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 22 pruebas.
- En [Movimientos](../../../frontend/README.md), partir de Caja con 125,10 y tarjeta con deuda de 40. Pagar 30, revisar, volver, confirmar, buscar y anular. Playwright verificó 95,10 y deuda 10, luego 125,10 y deuda 40. El patrimonio permaneció en 85,10. La prueba de navegador fue local.
- Antes de distribuir la candidata, completar las comprobaciones manuales de accesibilidad. El panel financiero corresponde al Día 16.
