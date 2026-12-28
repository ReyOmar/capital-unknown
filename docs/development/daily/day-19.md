# Día 19 — Seguimiento de presupuestos

Inicio en e92de10. HU-014. [Presupuestos](../../../frontend/src/app/budgets/budgets.html) muestra consumo, porcentaje, restante, gasto anterior y cambio en COP. El umbral es un entero de 1 a 100. Se eligió 80 % como valor inicial para los límites existentes y nuevos.

## Decisiones

[PostgresBudgets](../../../backend/infrastructure/driven-adapters/postgres/src/main/java/com/capitalunknown/postgres/PostgresBudgets.java) usa solo revisiones vigentes de gastos. Una coincidencia por categoría o pertenencia a la lista de etiquetas evita multiplicar filas. Dos presupuestos pueden solaparse. El mes anterior se compara aunque aún no hubiera límite en ese periodo.

[Budget](../../../backend/domain/model/src/main/java/com/capitalunknown/model/budget/Budget.java) calcula el estado sobre los importes exactos. Se redondea el porcentaje para presentarlo. El límite alcanzado y el exceso tienen prioridad sobre la alerta. La [migración V8](../../../backend/applications/app-service/src/main/resources/db/migration/V8__budget_thresholds.sql) guarda el umbral en la misma revisión del límite.

## Evidencia

Con Playwright en Chrome se registró un gasto de 110 con umbral del 70 %. Los límites 100, 110, 150 y 200 mostraron respectivamente exceso, límite alcanzado, alerta y consumo dentro del presupuesto. Los restantes fueron −10, 0, 40 y 90. La prueba de integración compara diciembre y enero, aplica el gasto a categoría y etiqueta y verifica la anulación. Ver [reproducción conjunta](day-20.md) y [accesibilidad](../../accessibility/matrix.md).
