# Reglas financieras y ejemplos de aceptación

Especificación para [historias](user-stories.md). Importes sintéticos en COP. Las políticas de precisión, sobregiro, archivo y reversión son propuestas de producto para validar con el propietario. Los ejemplos indican resultados esperados. Los recorridos implementados se documentan en el [progreso](../development/progress.md). RN-01 rige todos los recorridos, RN-02 todos los importes, RN-05 todas las fechas y RN-09 todas las escrituras, aunque una ficha destaque solo las reglas más relevantes.

## RN-01

**Propiedad.** La sesión determina el propietario de toda operación. Validar en cada lectura y escritura las cuentas, categorías, etiquetas y demás referencias, incluso destinos, filtros y exportaciones. Una referencia ajena debe producir el mismo resultado observable que una inexistente. Ningún error modifica datos.

## RN-02

**Representación.** Solo COP en el MVP. Importe decimal en texto sin agrupadores ni exponente, con punto y hasta dos decimales. Normalizar a dos al devolverlo. En pantalla usar es-CO. Evitar conversiones a coma flotante, incluso en el cliente. Objetivo de almacenamiento NUMERIC(19,2) y cálculo exacto con BigDecimal. Máximo por importe o saldo absoluto de cuenta, 99 999 999 999 999 999,99 COP. Rechazar exceso de rango o escala antes de guardar. Acumular totales sin truncar. Para cocientes redondear solo el resultado final a dos decimales con HALF_EVEN. Ejemplos de empate, 1.005 → 1.00 y 1.015 → 1.02. Nunca sumar monedas distintas.

## RN-03

**Saldo.** Saldo firmado al corte = apertura + suma de efectos vigentes hasta el corte. La apertura se registra una vez y queda fija. El historial explica todo cambio posterior. Un activo inicia con saldo no negativo y una tarjeta con deuda no negativa introducida como magnitud y representada con signo negativo. La apertura no es ingreso ni gasto. Patrimonio neto = suma de saldos firmados de todas las cuentas propias, incluidas las archivadas. No restar la deuda dos veces.

Para el MVP se propone permitir saldos negativos de activos con aviso, pues se registran hechos ya ocurridos. Mostrar un saldo positivo de tarjeta como saldo a favor. El archivo conserva saldo e historial y bloquea nuevas operaciones. Permitir anular operaciones previas para corregirlas, dejando trazabilidad. No permitir editar directamente la apertura, moneda ni naturaleza de una cuenta con historial.

## RN-04

**Movimientos.** Importe estrictamente positivo. INCOME suma al activo y EXPENSE resta al activo o aumenta la deuda de tarjeta. Exigir cuenta propia activa, fecha efectiva, descripción sin espacios vacíos como único contenido y una categoría compatible. Etiquetas opcionales y únicas por movimiento. Conservar identificador, propietario, moneda, estado, notas opcionales y marcas de creación y actualización. En la primera entrega registrar ingresos solo en activos. Un ADJUSTMENT futuro exige dirección explícita de aumento o disminución del saldo firmado y motivo. Excluirlo de ingreso y gasto.

## RN-05

**Tiempo.** Aplicar la zona del perfil, inicialmente America/Bogota. Usar la fecha efectiva local para informes y las marcas de registro para auditoría. Mes = desde el primer día incluido hasta el primer día del mes siguiente excluido. Una fecha futura se rechaza en el registro manual del MVP. En recurrencias solo la confirmación de una ocurrencia vencida o del día produce un movimiento real. Por ejemplo, el 1 de marzo a las 04:59 UTC aún es febrero en Bogotá y a las 05:00 UTC comienza marzo.

## RN-06

**Clasificación.** Una categoría principal por ingreso o gasto. Transferencias sin categoría ordinaria. Conservar referencias históricas al archivar etiquetas o categorías e impedir nuevas asignaciones archivadas. Cada total se calcula sobre identificadores de movimientos distintos. Un gasto de 80 con dos etiquetas puede aparecer en ambos grupos por 80, pero el gasto total sigue siendo 80. Los grupos por etiqueta se superponen.

## RN-07

**Correcciones y anulaciones.** Conservar el original, versiones y fecha de cambio. En una corrección retirar el efecto anterior y aplicar el nuevo de forma indivisible, también si cambia el periodo. Solo la última versión vigente aporta al saldo e informes de su fecha efectiva. Anular retira su efecto una vez y mantiene la operación consultable. No editar una anulación. Corregir transferencias anulando el par y registrando otra transferencia por separado.

## RN-08

**Transferencia.** Origen de tipo activo patrimonial y destino distinto, ambos propios, sin archivar y en COP. Aplicar −m al origen y +m al destino bajo una única referencia. Todo el par se confirma o se descarta, también al anular. Variación de patrimonio = 0. Variación de ingresos y gastos = 0. Para pagos a tarjeta se limita el pago a la deuda pendiente. Ejemplo, activo 100 y deuda 40 → pagar 30 deja activo 70 y deuda 10. El patrimonio sigue en 60.

## RN-09

**Reintentos y concurrencia.** Una intención de escritura se identifica por propietario, operación y clave de reintento. Repetirla con los mismos datos devuelve el resultado original sin otro efecto. Datos distintos bajo la misma clave generan conflicto. Dos intenciones independientes con igual importe son válidas. Ante ediciones simultáneas de la misma versión, solo una puede prosperar. La otra debe indicar conflicto y ofrecer recarga. Dos gastos independientes de 10 y 15 sobre 100 deben dejar 75. Un fallo parcial no deja efectos visibles.

## RN-10

**Indicadores posteriores al MVP.** Para un periodo, I y G suman magnitudes vigentes de ingresos y gastos respectivamente. Balance = I − G. Tasa de ahorro = 100 × balance / I si I > 0. Si I = 0 mostrar «Sin ingresos» y omitir el porcentaje. Proporción del gasto por grupo = 100 × gasto del grupo / G, sin porcentaje si G = 0. Comparar periodos mediante diferencia absoluta entre valores equivalentes. Dinero disponible = saldos de activos líquidos sin archivar − reservas vigentes. Puede ser negativo. Las obligaciones se muestran por separado.

## RN-11

**Presupuestos y metas.** Límite mensual L positivo. Consumo C = suma de gastos únicos del periodo que cumplen la categoría o etiqueta elegida. Restante = L − C, porcentaje = 100 × C / L. Alertar al alcanzar o superar el umbral configurado. Reserva = aportes − retiros, sin retiros superiores a la reserva. Todo aporte debe caber en el disponible. Progreso = 100 × reserva / objetivo positivo. Aporte mensual estimado = máximo entre cero y objetivo menos reserva, dividido entre meses de aporte restantes incluyendo el actual y el de vencimiento. Sin fecha u objetivo vencido, omitir proyección. Reservar cambia el disponible y deja intacto el patrimonio.

## RN-12

**Repetición e intercambio.** Si falta el día mensual elegido, usar el último del mes y conservar el día original para el siguiente. Cada ocurrencia solo se confirma una vez. Una coincidencia de fecha, cuenta, importe y descripción en CSV se señala para revisión. Nunca descartar coincidencias automáticamente. Excluir filas inválidas y exigir selección y confirmación antes de contabilizar. Mantener el origen de los movimientos para distinguir manuales, recurrencias e importaciones futuras.
