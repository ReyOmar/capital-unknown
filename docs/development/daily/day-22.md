# Día 22 — Importación y exportación

[HU-017](../../requirements/user-stories.md#hu-017) completa CU-10. En Movimientos se accede a [Intercambio CSV](../../../frontend/src/app/exchange/exchange.html). La plantilla y la exportación comparten ocho columnas. La importación admite 100 registros y 32 KiB por archivo. Los detalles están en el [contrato](../../api/README.md).

## Decisiones

[CsvFile](../../../backend/infrastructure/entry-points/reactive-web/src/main/java/com/capitalunknown/api/CsvFile.java) interpreta comillas, saltos de línea y punto y coma. El texto con apariencia de fórmula recibe un apóstrofo al exportar. [ExchangeService](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/movement/ExchangeService.java) señala coincidencias dentro del archivo y con movimientos vigentes. Se puede seleccionar una coincidencia legítima. Al confirmar vuelve a validar referencias y saldos. La [ADR-006](../../adr/006-csv.md) explica el comprobante y la reversión de un lote incompleto.

## Evidencia y reproducción

- Desde backend con JDK 21 y Docker ejecutar `./gradlew --max-workers=2 clean validateStructure build jacocoTestReport --no-build-cache`. Pasaron 77 pruebas Java. La [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) cubre propietarios distintos, reintentos simultáneos, cambios tras la revisión y dos pagos de 30 sobre una deuda de 50. Se revierten ambos pagos. Se amplió a 25 segundos el tiempo de respuesta del cliente de pruebas tras el vencimiento durante el inicio de sesión en [CI del Día 21](https://github.com/ReyOmar/capital-unknown/actions/runs/52677417617).
- Desde la raíz ejecutar `./scripts/database.ps1 Verify` y `./scripts/database.ps1 Down`. Se verificaron salud, privilegios y persistencia de V11 al reiniciar PostgreSQL. Se validó [OpenAPI](../../api/openapi.yaml) con openapi-spec-validator.
- Desde frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 40 pruebas.
- En Chrome con Playwright se descargó la plantilla y se cargaron dos gastos coincidentes de 20,01 COP y uno inválido. Cancelar dejó 100,00 COP. Al volver a cargar y confirmar solo uno quedaron 79,99 COP. El CSV descargado contenía un movimiento con descripción y notas neutralizadas. Ver [accesibilidad](../../accessibility/matrix.md).

## Evaluación de v0.2.0

El alcance previsto de los días 16 a 22 está implementado. Incluye resumen, informes, presupuestos, metas, recurrentes e intercambio CSV. El contrato queda como candidato 0.2.0-rc.1. Sin etiqueta ni publicación. Antes de distribuir conviene completar la verificación con lector y zoom reales y abrir la exportación en hojas de cálculo de destino. La exportación excluye etiquetas y anulaciones y no sustituye una copia de seguridad.

El Día 23 queda pendiente de solicitud.
