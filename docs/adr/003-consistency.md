# ADR-003 — Saldos derivados y exclusión por propietario

**Estado** — Aceptada para el diseño del Día 03. Aplica a RN-03, RN-07, RN-08 y RN-09.

## Contexto

Dos pagos concurrentes pueden examinar la misma deuda. Una respuesta perdida puede provocar una segunda petición. Deben conservarse versiones y cuadrar saldos sin duplicar el gasto.

## Alternativas

Actualizar saldos almacenados da lecturas rápidas, pero exige reconciliar cada corrección con el historial. Mantener dos movimientos independientes por traslado incrementa los estados inconsistentes posibles. Bloquear cuentas por separado ofrece más paralelismo y obliga a ordenar los bloqueos y coordinar el catálogo. El historial con una cabecera por operación y un bloqueo por titular favorece la comprobación del MVP.

## Decisión

Derivar saldos de apertura y revisiones vigentes. Representar el par con un solo movimiento. Usar una transacción R2DBC por intención, bloqueo de la fila del titular antes de leer el estado financiero, versiones para detectar ediciones antiguas y resultado de reintento persistente. Aplicar [el protocolo completo](../architecture/consistency.md) también a las rutas de archivo.

## Consecuencias

Las escrituras de una misma persona esperan entre sí. Las de distintos titulares pueden avanzar independientemente. La lectura crece con el historial y la tabla de resultados ocupa espacio. Medir antes de introducir resúmenes o reducir la granularidad del bloqueo. Si se añade una ruta que eluda el protocolo, se pierde la garantía. Probar carreras, rollback y reintentos con PostgreSQL.

Fundamento técnico en [bloqueos de PostgreSQL](https://www.postgresql.org/docs/current/explicit-locking.html), [aislamiento de transacciones](https://www.postgresql.org/docs/current/transaction-iso.html) y [transacciones reactivas con Spring](https://docs.spring.io/spring-framework/reference/data-access/transaction/programmatic.html).
