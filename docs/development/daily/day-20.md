# Día 20 — Metas financieras

HU-015. El [formulario de metas](../../../frontend/src/app/goals/goals.html) permite crear objetivos con descripción y fecha opcionales, aportar y retirar. El estado se deriva del importe reservado y la fecha local. Alcanzar el objetivo tiene prioridad sobre el vencimiento. [Goal](../../../backend/domain/model/src/main/java/com/capitalunknown/model/goal/Goal.java) incluye ambos meses extremos al proyectar y omite la estimación sin fecha vigente.

## Decisiones

La [ADR-004](../../adr/004-goal-reserves.md) explica el registro de aportes y retiros. [GoalService](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/goal/GoalService.java) verifica el disponible y las reservas bajo el bloqueo del titular. El panel descuenta las reservas una sola vez y mantiene los saldos de cuentas intactos.

## Evidencia y reproducción de ambos días

- Desde backend con Docker y JDK 21 ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. Pasaron 69 pruebas Java. La [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) comprueba aislamiento, reintentos y dos aportes simultáneos de 60 sobre 100 disponibles. Solo uno se acepta.
- Desde la raíz ejecutar `./scripts/database.ps1 Verify` y luego `./scripts/database.ps1 Down`. Se verificaron permisos y persistencia de V9 tras el reinicio. Se validó [OpenAPI](../../api/openapi.yaml) con openapi-spec-validator.
- En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 32 pruebas.
- En Chrome con Playwright se usó un saldo de 100 después del gasto del Día 19. Reservar 30 para un objetivo de 60 dio 50 % y disponible 70. Se rechazó retirar 31. Retirar 10 dejó 20 reservados, disponible 80 y patrimonio 100. La prueba de navegador fue local. Quedan pendientes zoom y lector de pantalla reales.

La siguiente sesión corresponde a movimientos recurrentes.
