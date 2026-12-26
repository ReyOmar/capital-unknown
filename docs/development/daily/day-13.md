# Día 13 — Ingresos y gastos

Inicio en a7e0c8d. El [contrato de la API](../../api/README.md) incorpora registro, consulta individual, historial, corrección, anulación y consulta paginada. El Día 14 corresponde a la interacción en Angular.

## Decisiones

- [Movement](../../../backend/domain/model/src/main/java/com/capitalunknown/model/movement/Movement.java) representa una versión. Mantiene el importe positivo en COP a dos decimales. Un ingreso suma al activo y un gasto resta, también en tarjeta. Se permite anular tras archivar la cuenta. La fecha máxima se evalúa en la zona del titular.
- [MovementUseCases](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/movement/MovementUseCases.java) coordina la transacción. Con bloqueo de la fila del titular se consulta primero la clave de reintento. La propia revisión inmutable sirve como comprobante. Cambiar los datos con la misma clave devuelve conflicto. Las ediciones compiten por la versión esperada.
- [V5](../../../backend/applications/app-service/src/main/resources/db/migration/V5__movements.sql) conecta la revisión con su clasificación mediante restricciones diferidas al confirmar. Solo la vigente con estado POSTED contribuye al saldo. Las etiquetas se consultan aparte del cálculo monetario. Se preserva el saldo original de cada respuesta de edición de cuenta para los reintentos. El cálculo al leer evita mantener dos saldos sincronizados. Queda medir su coste con historiales grandes.

## Evidencia local

Desde backend, con Docker y JDK 21, ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. Para Linux seguir la [guía de CI](../../testing/quality.md). Desde la raíz, ejecutar `./scripts/database.ps1 Verify` y después `./scripts/database.ps1 Down`. V5 persistió tras reiniciar con salud y permisos comprobados. Se validó OpenAPI con openapi-spec-validator.

Pasaron 46 pruebas Java, incluidas 10 de integración. [SessionIntegrationTest](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) cubre los siguientes casos.

- Apertura 100 e ingreso de 25,10 repetido con la misma clave dejan 125,10. Una tarjeta con apertura cero y compra de 20 queda en −20.
- Gasto de 80 con dos etiquetas sobre 100 deja 20 y un solo resultado. Una etiqueta ajena revierte la escritura y permite reutilizar la clave.
- Un gasto de 20 en enero corregido a 15 en febrero deja enero sin ese registro y saldo 85. Tras archivar la cuenta, anular dos veces con la misma clave devuelve el saldo a 100. El historial conserva tres versiones.
- Gastos concurrentes de 10 y 15 dejan 75. Dos correcciones de la misma versión producen un éxito y un conflicto. Tres gastos iguales del mismo día aparecen una sola vez cada uno en dos páginas.
- Rechazo de importes inválidos, desbordamiento, fecha futura y acceso cruzado. La prueba unitaria del caso de uso fija un reloj en la frontera de fecha de Bogotá.

El trabajo pendiente de CU-06 incluye el formulario, confirmaciones, avisos y revisión de accesibilidad del Día 14. Las transferencias se reservan al Día 15.
