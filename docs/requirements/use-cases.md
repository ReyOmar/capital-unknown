# Casos de uso principales

El actor es la persona titular. Salvo UC-01, debe tener sesión vigente. Cada recorrido se limita a recursos propios y se debe poder realizar con teclado. Los ejemplos usan COP sintéticos. Las excepciones conservan el estado previo salvo una operación ya confirmada cuyo resultado se recupera al reintentar.

## UC-01

**Entrar, consultar el perfil y salir · HU-001 y HU-002.** Existe un perfil habilitado.

1. La persona presenta sus credenciales y abre su perfil.
2. Comprueba nombre, correo, moneda y zona. Solicita salir.
3. La sesión pierde acceso. Al regresar a una ruta privada, se exige autenticación.

Credenciales inválidas producen un error genérico. Una referencia ajena no revela datos ni existencia del recurso.

## UC-02

**Organizar cuentas · HU-003 y HU-019.** Puede partir de una lista vacía.

1. Elegir tipo, nombre, moneda y apertura. Para tarjeta introducir la deuda como magnitud.
2. Revisar el saldo resultante, consultar movimientos y editar el nombre. Personalización visual opcional en una entrega posterior.
3. Confirmar archivo. La cuenta desaparece de las opciones de registro y conserva su saldo e historial.

Una moneda distinta de COP impide crear la cuenta. Cancelar el archivo mantiene el estado activo.

## UC-03

**Preparar clasificaciones · HU-004.** Existe un catálogo de inicio.

1. Elegir ingreso o gasto y consultar las categorías del tipo seleccionado.
2. Crear una categoría propia y dos etiquetas, editar sus nombres y asignarlas en UC-04.
3. Archivar una etiqueta y comprobar que sigue en la consulta histórica.

Si otra sesión archiva una clasificación antes del guardado, solicitar otra selección sin perder los demás datos.

## UC-04

**Registrar una operación · HU-005, HU-006 y HU-012.** Hay cuenta operativa y categoría compatible.

1. Abrir el registro rápido y elegir ingreso o gasto.
2. Completar cuenta, importe, fecha, descripción y categoría. Añadir etiquetas o notas si procede.
3. Confirmar, anunciar el resultado y mostrar el movimiento y el nuevo saldo.

Ante entrada inválida orientar al primer error. Si la respuesta se pierde tras confirmar, reintentar la misma intención y recuperar una única operación.

## UC-05

**Conciliar el historial · HU-007.** Puede no haber movimientos.

1. Elegir cuenta y periodo, añadir filtros y ordenar.
2. Avanzar de página y abrir el detalle de una operación.
3. Volver conservando la consulta. Los filtros no modifican saldos.

Distinguir una cuenta sin movimientos de una búsqueda sin coincidencias. Permitir borrar filtros en ambos casos.

## UC-06

**Rectificar el historial · HU-008 y HU-009.** Se ha seleccionado un movimiento vigente.

1. Consultar la versión actual y escoger corrección o anulación.
2. Para una corrección revisar los nuevos datos. Para anular, confirmar la retirada del efecto.
3. Comprobar saldo, periodos afectados y trazabilidad. Una transferencia se anula completa mediante UC-07.

Si cambió la versión, mostrar el conflicto y permitir recargar. El ajuste independiente de HU-020 queda fuera del MVP y exigirá motivo y dirección.

## UC-07

**Transferir y pagar tarjeta · HU-010 y HU-011.** Existe un activo de origen y otra cuenta operativa.

1. Elegir origen, destino, fecha e importe. Si el destino es tarjeta, revisar la deuda.
2. Confirmar una vez y consultar la misma referencia desde ambas cuentas.
3. Verificar los saldos y el patrimonio. Si se anula el par, revertir los dos efectos.

Rechazar destino idéntico, ajeno o archivado y sobrepago. Si falla la segunda parte, ninguna cuenta cambia. Una respuesta perdida se resuelve con la misma intención.

## UC-08

**Planificar y revisar · HU-013 a HU-018, después del MVP.** Existe un perfil y puede haber historial vacío.

1. Elegir periodo, revisar resumen y comparar la tabla con la distribución gráfica.
2. Según la necesidad, fijar un límite, reservar fondos o programar un recordatorio. Solo confirmar una ocurrencia si se realizó la operación.
3. Para intercambiar datos, revisar filas y confirmar la selección o solicitar una exportación propia. Consultar el resumen actualizado y aplicar preferencias.

Sin historial mostrar orientación inicial. Cancelar la importación no agrega movimientos. En privacidad, mantener cifras ocultas en todas las vistas.

## Recorrido de aceptación del MVP

| Paso | Efectivo | Ahorro | Saldo firmado de tarjeta | Patrimonio | Gasto acumulado |
| --- | ---: | ---: | ---: | ---: | ---: |
| Abrir tres cuentas | 100000 | 0 | 0 | 100000 | 0 |
| Gastar 20000 en efectivo | 80000 | 0 | 0 | 80000 | 20000 |
| Trasladar 30000 y reintentar la misma intención | 50000 | 30000 | 0 | 80000 | 20000 |
| Comprar por 10000 con tarjeta | 50000 | 30000 | -10000 | 70000 | 30000 |
| Pagar 6000 desde ahorro | 50000 | 24000 | -4000 | 70000 | 30000 |
| Anular el pago | 50000 | 30000 | -10000 | 70000 | 30000 |

El patrimonio y el gasto se usan como valores de control desde el MVP. Su presentación en el dashboard corresponde a la sesión 16.
