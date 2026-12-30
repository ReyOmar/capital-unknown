# ADR-005 — Confirmación de movimientos recurrentes

## Estado

Aceptada en el Día 21 para [HU-016](../requirements/user-stories.md#hu-016).

## Contexto

Un vencimiento recuerda una operación pendiente. Solo el titular puede indicar que ocurrió. Las fechas de fin de mes, los reintentos y las confirmaciones concurrentes deben dar un resultado verificable.

## Alternativas

Crear filas futuras exige distinguir previsiones de hechos al calcular cada saldo. Guardar una única fecha mutable simplifica la consulta, pero sumar un mes al 28 de febrero puede desplazar el 31 de marzo y dificulta reconstruir reintentos.

## Decisión

Se conserva la fecha inicial y se calcula la próxima sumando tantos intervalos como comprobantes de confirmación existan. Se cuentan semanas, periodos de 15 días, meses o años completos desde el inicio. El ajuste al último día solo afecta al periodo corto. La pausa suspende los avisos y conserva la primera fecha pendiente al reanudar.

Cada confirmación exige la fecha revisada y una clave de intención. Bajo el [bloqueo del titular](003-consistency.md), se comprueba primero si existe un resultado para esa clave. Para una operación nueva se verifica la fecha pendiente y se usan las mismas reglas de cuenta, categoría y fecha local que para un movimiento manual. Una transacción guarda el movimiento de origen RECURRING y su comprobante único por titular, serie y fecha.

## Consecuencias

La consulta y la pausa dejan el saldo intacto. Una segunda petición con otra clave para la misma fecha recibe un conflicto. Una anulación revierte el saldo y conserva el comprobante. La consulta cuenta filas de historial y las fechas atrasadas se confirman en orden. Revisar el cálculo si crece el coste medido o se admiten excepciones y saltos. Las [pruebas de integración](../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) ejercitan ambos tipos de reintento y la anulación.
