# Día 16 — Panel financiero

Inicio en a8eb19c. Primera parte de CU-08. [Inicio](../../../frontend/src/app/dashboard/dashboard.html) presenta el patrimonio, el disponible, los saldos, el balance del mes y los cinco movimientos vigentes más recientes. Sin cuentas se conserva la bienvenida. La segunda parte de CU-08, con comparaciones y gráficos, corresponde al Día 17.

## Decisiones

- [DashboardQuery](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/dashboard/DashboardQuery.java) obtiene del perfil la zona horaria. El primer día del mes está incluido y el del siguiente queda fuera. Se usa fecha efectiva para el mes y fecha de creación para desempatar movimientos del mismo día.
- [PostgresDashboard](../../../backend/infrastructure/driven-adapters/postgres/src/main/java/com/capitalunknown/postgres/PostgresDashboard.java) reúne saldos, movimientos recientes y totales en una sola consulta. Consultar los tres por separado permitiría que una escritura concurrente dejara cifras de instantes distintos. Se reutiliza la vista de saldos de la [ADR-003](../../adr/003-consistency.md). Las sumas consideran revisiones vigentes sin unir etiquetas. El límite de cinco opera solo en la lista reciente.
- [Dashboard](../../../backend/domain/model/src/main/java/com/capitalunknown/model/dashboard/Dashboard.java) suma todos los saldos firmados para el patrimonio. Para el disponible se consideran líquidos efectivo, ahorros, corrientes y billeteras activas. Se excluyen otros activos y tarjetas. Las reservas aún no existen. La tasa se redondea al final a dos decimales con HALF_EVEN y se omite sin ingresos. Los importes viajan como texto.

## Verificación reproducible

Con Docker y JDK 21, en backend ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Validar [OpenAPI](../../api/openapi.yaml) con openapi-spec-validator.

El libro de [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) parte de 80 en efectivo, 0 en ahorros y deuda de 40. Incluye gasto previo de 30, ingreso del mes de 100, gasto del mes de 30 y transferencia interna de 20. Se esperan patrimonio 80, disponible 120, balance mensual 70 y ahorro 70 %. Un segundo titular obtiene listas vacías. Otro caso verifica seis gastos de 1,01 y una corrección a 2,03. El total de 8,09 vuelve a 6,06 tras anular la corrección completa, aunque la lista muestre solo cinco filas.

Las pruebas de dominio incluyen saldo disponible negativo, archivos, redondeo y cambio de mes a las 05:00 UTC en Bogotá. La [matriz de accesibilidad](../../accessibility/matrix.md) recoge las pruebas del navegador. Quedan pendientes la comprobación con lector de pantalla real y el zoom manual.
