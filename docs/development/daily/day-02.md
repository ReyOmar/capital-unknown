# Día 02 — Análisis de requerimientos

Punto de partida, main limpio en `1cdf691`. Se revisaron las instrucciones, el plan, la visión, el alcance, el backlog y el progreso. El commit local `9a279a7` reúne la especificación. Para localizar el cierre, usar `git log -1 --oneline -- docs/development/daily/day-02.md`.

## Entregables

- [20 requisitos funcionales y prioridades](../../requirements/functional.md) y [10 requisitos de calidad](../../requirements/non-functional.md).
- [12 reglas](../../requirements/business-rules.md) y [8 casos de uso](../../requirements/use-cases.md) con resultados esperados en COP.
- [20 historias y Definition of Done](../../requirements/user-stories.md). Doce son indispensables, seis están previstas después del MVP, una es opcional y una queda sin fecha.

## Supuestos que requieren revisión de producto

Se propone representar las deudas con signo negativo, admitir activos negativos con aviso y rechazar pagos superiores a la deuda. Archivar conserva el patrimonio y retira la cuenta del disponible. El registro manual excluye fechas futuras. Los importes admiten dos decimales y se rechaza el exceso de escala. Las correcciones actualizan el periodo efectivo conservando las versiones anteriores. Ver RN-02 a RN-08 antes de implementar.

## Validación de la especificación

Se compararon identificadores y prioridades RF/HU, enlaces y anclas locales, dependencias hacia historias anteriores y presencia de criterios y dos escenarios por historia. Se recalcularon las seis filas del recorrido de aceptación sumando efectivo y ahorro y restando la deuda. Tras anular el pago vuelven a quedar 70 000 COP de patrimonio y 30 000 COP de gasto. Se revisaron el diff, el índice y posibles datos privados.

Para repetir la revisión, seguir cada enlace del catálogo, contrastar las fichas con sus reglas y reproducir las operaciones de la tabla del último apartado de casos de uso. Ejecutar `git diff --check 1cdf691 HEAD`. Las comprobaciones se hicieron durante la sesión sin instalar herramientas ni añadir un validador al proyecto. Los 40 escenarios quedan pendientes de ejecución sobre software.

Sin bloqueos. CU-02 sigue en curso por el diseño pendiente. No se inició el Día 03.
