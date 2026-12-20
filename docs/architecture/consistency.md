# Consistencia financiera

## Una fuente de verdad

Para cada cuenta propia, sumar a la apertura los efectos de la [tabla de dominio](domain-model.md). Leer en una sola consulta la versión apuntada por cada cabecera. Proyectar una fila por efecto, con dos filas derivadas para transferencias, y agrupar por cuenta. Filtrar etiquetas por existencia sobre la revisión, sin multiplicar importes. Dos gastos distintos con igual valor cuentan dos veces. El listado de movimientos, en cambio, devuelve una sola fila por transferencia.

Validar 17 dígitos enteros y hasta dos decimales antes de persistir. Aceptar una magnitud cero solo para apertura y límites de consulta. Devolver dos decimales, sin exponente ni separador de miles. Validar el saldo firmado resultante de cada cuenta afectada. Usar acumulación exacta de mayor capacidad para el patrimonio. La zona del perfil determina el día actual.

## Protocolo común de escritura

1. Validar sesión, CSRF y forma del mensaje. Resolver el titular en servidor. Una operación es el método y la ruta concreta, incluido el identificador del recurso. Normalizar campos, escala, orden de propiedades y conjunto de etiquetas. Incluir la versión esperada en la huella del contenido.
2. Abrir una transacción reactiva READ COMMITTED. Tomar bloqueo de fila FOR UPDATE sobre el titular. Todas las mutaciones financieras, de cuenta y catálogo usan este protocolo. No hacer llamadas externas mientras se mantiene el bloqueo.
3. En una sentencia posterior consultar el resultado por titular, operación y clave. Si existe, devolver el estado y cuerpo guardados para la misma huella o 409 para otro contenido. Hacerlo antes de volver a comprobar la versión, incluso si el recurso ya cambió.
4. Leer bajo ese titular las referencias y el estado vigente. Rechazar una referencia ajena como ausente. Comprobar versión, tipo, archivo, límites y fecha. Para abonos limitar a la deuda actual y a la existente al cierre del día efectivo antes del abono. Una corrección posterior de una compra puede dejar saldo a favor. Mostrarlo sin modificar pagos históricos.
5. Escribir cabecera y primera revisión, o insertar la nueva revisión y avanzar la versión con condición sobre la anterior. Cero filas actualizadas implica conflicto. Guardar etiquetas de esa revisión y resultado exitoso de la intención dentro de la misma transacción. Conservar la clave durante la vida del historial en el MVP.
6. Emitir éxito solo después de confirmar. Un error antes del commit revierte todos los cambios, incluida la reserva del resultado. Si la comunicación falla al confirmar, el cliente conserva la clave y reintenta la misma petición. Para cambiar datos tras un conflicto, recargar y crear otra intención.

El bloqueo es por titular y la versión detecta ediciones basadas en vistas antiguas. No compartir una conexión entre operaciones paralelas del flujo. Usar una única consulta para lecturas que necesiten saldos coherentes entre cuentas. Los listados paginados se estabilizan por fecha e identificador con datos sin cambios.

## Casos para pruebas de integración posteriores

| Preparación y estímulo | Resultado esperado |
| --- | --- |
| Dos gastos independientes de 10 y 15 sobre 100 | 75 y dos referencias. Si ambos son 10, quedan 80. |
| Dos abonos distintos de 30 contra deuda 40 | Solo uno se confirma. El restante falla por sobrepago. |
| Dos correcciones de versión 1 | Una versión 2 y un conflicto. Repetir la ganadora con su clave devuelve el éxito original. |
| Interrupción después de insertar la revisión y antes del resultado | Ninguna revisión parcial, saldo anterior y clave reutilizable. |
| Respuesta perdida tras commit y dos reintentos | Una transferencia, misma referencia, dos efectos una sola vez. |
| Destino de otro titular o etiqueta ajena | 404 indistinguible de una referencia ausente, cero cambios. |
| Cuenta archivada tras una transferencia | Rechazar altas y correcciones. Permitir anulación completa por el titular. |
| Importe 1.001 o saldo resultante fuera de rango | 422 sin redondear ni persistir. |

Estas pruebas requieren PostgreSQL real en Testcontainers cuando exista el backend. Ver [decisión de concurrencia](../adr/003-consistency.md).
