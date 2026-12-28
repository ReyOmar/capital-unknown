# Día 18 — Presupuestos mensuales

Inicio en 860f53d. Primera parte de CU-09 y HU-014. Se implementaron creación, consulta y edición de límites en COP. El consumo, los restantes, los umbrales y las alertas corresponden al Día 19.

## Decisiones

- [Budget](../../../backend/domain/model/src/main/java/com/capitalunknown/model/budget/Budget.java) exige un límite positivo con hasta dos decimales. Cada titular puede tener un límite por mes y clasificación. Se admiten etiquetas y categorías de gasto activas. Si se archivan se mantienen visibles en modo de consulta. El límite no afecta saldos ni reservas.
- [BudgetService](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/budget/BudgetService.java) aplica el bloqueo por titular de la [ADR-003](../../adr/003-consistency.md). Primero busca el comprobante, luego valida la clasificación y la versión. Dos cambios concurrentes sobre la misma versión no pueden sobrescribirse.
- [V7](../../../backend/applications/app-service/src/main/resources/db/migration/V7__budgets.sql) guarda revisiones inmutables con referencia al catálogo del titular. Actualizar una única fila ahorraría espacio, pero exigiría conservar los comprobantes por separado. La [API](../../api/README.md) usa versión cero para crear y la vigente para editar.

## Verificación y reproducción

Con Docker y JDK 21 ejecutar en backend `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. Desde la raíz ejecutar `./scripts/database.ps1 Verify` y después `./scripts/database.ps1 Down`. Se verificó V7 tras reiniciar PostgreSQL, junto con salud y permisos del rol de ejecución. Pasaron 63 pruebas Java, incluidas las de [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) para aislamiento, CSRF, concurrencia, claves repetidas, meses independientes, importes e históricos archivados.

Desde frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 30 pruebas. El contrato pasó openapi-spec-validator.

En [Presupuestos](../../../frontend/README.md) se rechazó cero, se creó un límite de 150,25 por categoría, se editó a 200 y se guardó otro de 99,99 para una etiqueta. Al recargar permanecían ambos límites y al consultar otro mes apareció la lista vacía. El recorrido con Playwright y axe fue local. Ver [matriz de accesibilidad](../../accessibility/matrix.md).
