# Día 17 — Análisis financiero

Inicio en a1cf454. Cierre de CU-08. La sección [Informes](../../../frontend/src/app/reports/reports.html) permite elegir de uno a doce meses, consultar la tendencia mensual y comparar ingresos, gastos y balance con el intervalo inmediatamente anterior. El mes actual es parcial y se indica en la interfaz.

## Decisiones

- [ReportQuery](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/report/ReportQuery.java) limita el periodo al mes local del perfil. Se incluye el primer día del inicio y se excluye el primer día posterior al intervalo. Los meses vacíos aparecen con ceros.
- [PostgresReports](../../../backend/infrastructure/driven-adapters/postgres/src/main/java/com/capitalunknown/postgres/PostgresReports.java) usa una sola consulta por titular sobre las revisiones vigentes. Se excluyen transferencias y anulaciones. Unir etiquetas antes de calcular los totales multiplicaría los importes. Solo se expanden al calcular sus propios grupos. Los nombres se consultan en el catálogo actual.
- [Report](../../../backend/domain/model/src/main/java/com/capitalunknown/model/report/Report.java) calcula el balance y redondea el porcentaje de cada grupo sobre el gasto global con HALF_EVEN a dos decimales. Sin gastos no hay grupos. La variación en COP se muestra con signo.
- Los importes de cada barra están en su propia celda de tabla con encabezados. Las barras decorativas se ocultan a tecnologías de asistencia. Ingresos y gastos comparten escala mensual. Se usan centavos enteros para calcular el ancho.

## Evidencia reproducible

Con Docker y JDK 21 ejecutar en backend `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Validar [OpenAPI](../../api/openapi.yaml) con openapi-spec-validator.

La [prueba de integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) compara enero y febrero de 2025 con noviembre y diciembre de 2024. Con gastos de 80 etiquetado dos veces y 20 sin etiqueta, el total y la categoría suman 100. Las dos etiquetas representan 80 % cada una y Sin etiqueta el 20 %. Un gasto anterior de 20 da un cambio de +80. Febrero aparece en cero. Al anular el gasto de 80 quedan 20. Se probaron aislamiento, sesión e intervalos inválidos.

En el recorrido de [accesibilidad](../../accessibility/matrix.md) se usaron ingresos de 200 y gasto anterior de 60. Se verificó el cambio de +40 en gastos, la barra mensual del 50 % frente a los ingresos y la de etiqueta del 80 %. La prueba de navegador fue local. El Día 18 corresponde a presupuestos.
