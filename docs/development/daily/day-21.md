# Día 21 — Movimientos recurrentes

[HU-016](../../requirements/user-stories.md#hu-016) completa CU-09. En [Recurrentes](../../../frontend/src/app/recurring/recurring.html) se programa un ingreso o gasto en COP con cuenta y categoría propias. Los avisos se consultan dentro de la aplicación. Las fechas pendientes se revisan de una en una, incluida la primera que quedó pendiente al pausar.

## Decisiones y límites

[Series](../../../backend/domain/model/src/main/java/com/capitalunknown/model/recurring/Series.java) calcula cada fecha desde el inicio. La frecuencia quincenal equivale a 15 días. Se conserva el día original tras meses cortos y años no bisiestos. [RecurringService](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/movement/RecurringService.java) coordina la confirmación con la escritura del movimiento. Ver [ADR-005](../../adr/005-recurring.md) y [contrato](../../api/README.md). Una cuenta o categoría archivada impide nuevas confirmaciones. No hay cargos automáticos ni avisos externos.

## Evidencia y reproducción

- Desde backend con JDK 21 y Docker ejecutar `./gradlew validateStructure build jacocoTestReport --no-build-cache`. Pasaron 73 pruebas sin omisiones, arquitectura, reglas de estilo y generación de informes. Gradle avisa sobre funciones obsoletas y queda margen de cobertura en PIT.
- [SeriesTest](../../../backend/domain/model/src/test/java/com/capitalunknown/model/recurring/SeriesTest.java) cubre el 31 de enero, 28 de febrero y 31 de marzo de 2027, el 29 de febrero y los intervalos fijos. La [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) verifica aislamiento, fechas futuras, pausa, reanudación, carreras con claves iguales y distintas, anulación y reintento.
- Desde la raíz ejecutar `./scripts/database.ps1 Verify` y `./scripts/database.ps1 Down`. Se comprobaron salud, privilegios del rol y persistencia de V10 después de reiniciar PostgreSQL. El contrato pasó `openapi-spec-validator docs/api/openapi.yaml`.
- En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 36 pruebas, incluida la cancelación con Escape.
- En Chrome con Playwright local, crear una cuenta de 100,00 COP y programar un gasto mensual de 20,01 COP desde el 31/01/2025. Pausar oculta Revisar. Reanudar, abrir Revisar, cancelar con Escape y volver a abrir. Al confirmar se observaron 79,99 COP y próxima fecha 28/02/2025. Ver [matriz de accesibilidad](../../accessibility/matrix.md).

El Día 22 queda pendiente de solicitud.
