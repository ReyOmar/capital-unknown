# Historias de usuario

Cada ficha enlaza su descripción funcional, reglas y caso de uso. Los escenarios P y N son ejemplos de aceptación previstos con datos sintéticos, pendientes de ejecución. La prioridad sigue el [criterio MoSCoW](functional.md). Las dependencias indican qué capacidades deben estar disponibles para verificar el recorrido completo.

## Definition of Done

Una historia solo se considera terminada cuando se cumplen todas estas condiciones.

1. Los criterios y ambos escenarios se demuestran con pruebas reproducibles, incluidas las reglas asociadas y los límites pertinentes. Añadir regresión para cada defecto corregido.
2. Se aporta evidencia de los [requisitos de calidad](non-functional.md) aplicables, incluido acceso cruzado cuando haya recursos y teclado cuando haya interfaz. Documentar cualquier criterio que no aplique y el motivo.
3. Compilación, análisis y pruebas correspondientes pasan sin ocultar fallos. Para cambios monetarios comprobar saldos e informes antes y después, también en reintentos y errores.
4. Revisar el diff, eliminar datos privados y actualizar documentación, backlog y registro diario con resultados y riesgos. Adjuntar referencias de pruebas al cerrar la historia.

Esta definición se refiere a la entrega de software. La sesión de análisis solo verifica que las fichas estén completas y sean coherentes.

## HU-001

**Acceso y perfil** · Must Have

Como titular, quiero iniciar sesión y revisar mi perfil para proteger mis datos.

- **Descripción** — [RF-001](functional.md) · Autenticar al titular, consultar nombre, correo, moneda y zona, y cerrar sesión.
- **Dependencias** — Perfil de prueba previamente habilitado.
- **Recorrido** — [UC-01](use-cases.md#uc-01). **Reglas** — [RN-01](business-rules.md#rn-01).
- **Aceptación** — El cierre invalida la sesión y las rutas privadas exigen autenticación.
- **Prueba P-001** — Entrar con datos válidos y ver COP y America/Bogota.
- **Prueba N-001** — Tras salir, volver al perfil exige iniciar sesión de nuevo.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-002

**Aislamiento** · Must Have

Como titular, quiero ver solo mis recursos para mantener mis finanzas privadas.

- **Descripción** — [RF-002](functional.md) · Restringir listados, búsquedas, detalles y cambios al propietario autenticado.
- **Dependencias** — [HU-001](#hu-001).
- **Recorrido** — [UC-01](use-cases.md#uc-01). **Reglas** — [RN-01](business-rules.md#rn-01).
- **Aceptación** — Ninguna respuesta revela datos de otra persona ni permite modificarlos.
- **Prueba P-002** — Con dos perfiles, A solo lista sus cuentas.
- **Prueba N-002** — A intenta editar una cuenta de B y recibe la misma respuesta que para una inexistente. B conserva su saldo.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-003

**Cuentas** · Must Have

Como titular, quiero abrir y organizar mis cuentas para conocer mi posición inicial.

- **Descripción** — [RF-003](functional.md) · Crear, listar, consultar, renombrar y archivar efectivo, ahorro, corriente, billetera, tarjeta y otros activos.
- **Dependencias** — [HU-002](#hu-002).
- **Recorrido** — [UC-02](use-cases.md#uc-02). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-02](business-rules.md#rn-02), [RN-03](business-rules.md#rn-03).
- **Aceptación** — Mostrar tipo, nombre, moneda, apertura, saldo, estado, fecha e historial. Archivar conserva el historial.
- **Prueba P-003** — Abrir efectivo con 100 y tarjeta con deuda 40 da patrimonio 60.
- **Prueba N-003** — Archivar efectivo y tratar de gastar en él deja el patrimonio en 60.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-004

**Clasificación** · Must Have

Como titular, quiero organizar categorías y etiquetas para analizar cada compra desde varias perspectivas.

- **Descripción** — [RF-004](functional.md) · Ofrecer el catálogo del apartado 6.4 de las directrices y crear, editar y archivar clasificaciones propias con nombre, color e icono.
- **Dependencias** — [HU-002](#hu-002).
- **Recorrido** — [UC-03](use-cases.md#uc-03). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-06](business-rules.md#rn-06).
- **Aceptación** — Separar ingresos de gastos y permitir varias etiquetas sin repetir la misma asociación.
- **Prueba P-004** — Asignar dos etiquetas a un gasto de 80 conserva un total de 80.
- **Prueba N-004** — Una etiqueta archivada sigue visible en el historial y queda fuera del selector de altas.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-005

**Ingresos** · Must Have

Como titular, quiero registrar un ingreso para actualizar mi saldo disponible.

- **Descripción** — [RF-005](functional.md) · Registrar un ingreso manual con cuenta, importe, categoría, fecha y descripción.
- **Dependencias** — [HU-003](#hu-003), [HU-004](#hu-004).
- **Recorrido** — [UC-04](use-cases.md#uc-04). **Reglas** — [RN-02](business-rules.md#rn-02), [RN-03](business-rules.md#rn-03), [RN-04](business-rules.md#rn-04), [RN-05](business-rules.md#rn-05), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Una intención válida incrementa una vez el saldo y los ingresos del mes efectivo.
- **Prueba P-005** — Sobre 100 registrar 25.10 dos veces con la misma clave deja 125.10.
- **Prueba N-005** — Importes 0, −1 o 1.001 y una fecha de mañana se rechazan sin cambios.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-006

**Gastos** · Must Have

Como titular, quiero anotar rápidamente un gasto para saber cuánto consumí.

- **Descripción** — [RF-006](functional.md) · Ofrecer registro rápido desde la navegación y admitir notas y etiquetas opcionales.
- **Dependencias** — [HU-003](#hu-003), [HU-004](#hu-004).
- **Recorrido** — [UC-04](use-cases.md#uc-04). **Reglas** — [RN-02](business-rules.md#rn-02), [RN-03](business-rules.md#rn-03), [RN-04](business-rules.md#rn-04), [RN-05](business-rules.md#rn-05), [RN-06](business-rules.md#rn-06), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Mostrar confirmación y saldo actualizado. Una compra con tarjeta aumenta la deuda y el gasto una vez.
- **Prueba P-006** — Registrar 20 en una tarjeta sin deuda deja deuda 20 y gasto 20.
- **Prueba N-006** — Una categoría de ingreso impide guardar el gasto y conserva el formulario.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-007

**Consulta** · Must Have

Como titular, quiero buscar y filtrar movimientos para reconciliar el historial con mis saldos.

- **Descripción** — [RF-007](functional.md) · Combinar texto de descripción, cuenta, categoría, etiquetas, fechas y montos con orden y paginación.
- **Dependencias** — [HU-005](#hu-005), [HU-006](#hu-006).
- **Recorrido** — [UC-05](use-cases.md#uc-05). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-05](business-rules.md#rn-05), [RN-06](business-rules.md#rn-06).
- **Aceptación** — Aplicar límites inclusivos, cualquiera de las etiquetas seleccionadas y coincidencia de todos los demás filtros. Desempatar por identificador.
- **Prueba P-007** — Tres resultados con la misma fecha en páginas de dos devuelven tres registros únicos sin cambios intermedios.
- **Prueba N-007** — Un mínimo mayor que el máximo muestra error. Una búsqueda sin coincidencias permite limpiar filtros.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-008

**Corrección** · Must Have

Como titular, quiero corregir un ingreso o gasto para reparar errores de registro.

- **Descripción** — [RF-008](functional.md) · Modificar importe, fecha y clasificación conservando versiones y notas.
- **Dependencias** — [HU-007](#hu-007).
- **Recorrido** — [UC-06](use-cases.md#uc-06). **Reglas** — [RN-04](business-rules.md#rn-04), [RN-05](business-rules.md#rn-05), [RN-07](business-rules.md#rn-07), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Recalcular ambos periodos y mostrar el cambio en el historial. Rechazar ediciones obsoletas.
- **Prueba P-008** — Cambiar un gasto de 20 de enero por 15 de febrero sobre 100 deja 85, enero 0 y febrero 15.
- **Prueba N-008** — Dos ediciones de la misma versión producen un éxito y un conflicto.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-009

**Anulación** · Must Have

Como titular, quiero anular un movimiento para deshacer un registro sin perder evidencia.

- **Descripción** — [RF-009](functional.md) · Solicitar confirmación y mantener visible la operación anulada con su estado.
- **Dependencias** — [HU-007](#hu-007).
- **Recorrido** — [UC-06](use-cases.md#uc-06). **Reglas** — [RN-03](business-rules.md#rn-03), [RN-07](business-rules.md#rn-07), [RN-08](business-rules.md#rn-08), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Excluir el efecto del saldo y de los totales una sola vez. Cancelar la confirmación conserva el original.
- **Prueba P-009** — Anular dos veces el mismo gasto de 20 sobre apertura 100 deja 100.
- **Prueba N-009** — Intentar editar el movimiento anulado deja el saldo y el historial financiero intactos.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-010

**Transferencias** · Must Have

Como titular, quiero mover fondos entre mis cuentas para evitar ingresos y gastos ficticios.

- **Descripción** — [RF-010](functional.md) · Mostrar origen, destino e importe antes de confirmar y enlazar ambos efectos para consulta y anulación.
- **Dependencias** — [HU-003](#hu-003), [HU-009](#hu-009).
- **Recorrido** — [UC-07](use-cases.md#uc-07). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-02](business-rules.md#rn-02), [RN-05](business-rules.md#rn-05), [RN-07](business-rules.md#rn-07), [RN-08](business-rules.md#rn-08), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Confirmar y revertir ambos efectos juntos. Reintentar conserva la referencia y los totales ordinarios.
- **Prueba P-010** — De 80 y 0 transferir 30 dos veces con la misma clave deja 50 y 30. Anular devuelve 80 y 0.
- **Prueba N-010** — Origen igual al destino, destino ajeno o fallo entre efectos dejan ambos saldos intactos.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-011

**Pago de tarjeta** · Must Have

Como titular, quiero pagar una tarjeta desde un activo para evitar duplicar consumos.

- **Descripción** — [RF-011](functional.md) · Registrar el pago como transferencia y mostrar la deuda restante.
- **Dependencias** — [HU-010](#hu-010).
- **Recorrido** — [UC-07](use-cases.md#uc-07). **Reglas** — [RN-03](business-rules.md#rn-03), [RN-08](business-rules.md#rn-08), [RN-09](business-rules.md#rn-09).
- **Aceptación** — Mantener el gasto de la compra y el patrimonio al abonar la deuda.
- **Prueba P-011** — Con activo 100 y compra de 40 pagar 30 deja deuda 10, gasto 40 y patrimonio 60.
- **Prueba N-011** — Intentar pagar 11 sobre deuda 10 se rechaza sin cambios.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-012

**Acceso con teclado** · Must Have

Como persona que usa teclado, quiero completar el registro sin ratón para gestionar mis gastos con autonomía.

- **Descripción** — [RF-012](functional.md) · Ofrecer salto al contenido, foco visible, controles etiquetados y errores asociados.
- **Dependencias** — [HU-006](#hu-006).
- **Recorrido** — [UC-04](use-cases.md#uc-04). **Reglas** — [RN-02](business-rules.md#rn-02), [RN-04](business-rules.md#rn-04).
- **Aceptación** — Completar el flujo solo con teclado y anunciar el resultado. Al cerrar un diálogo devolver el foco al control inicial.
- **Prueba P-012** — Llegar al registro, guardar 10 y volver al listado con teclado.
- **Prueba N-012** — Enviar importe vacío lleva al error asociado y permite corregirlo sin perder la cuenta.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-013

**Resumen e informes** · Should Have

Como titular, quiero consultar tendencias para entender mi balance.

- **Descripción** — [RF-013](functional.md) · Mostrar patrimonio, cuentas, disponible, últimos movimientos, pagos, metas y presupuestos cuando existan, con gráficos y tablas equivalentes.
- **Dependencias** — [HU-010](#hu-010).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-06](business-rules.md#rn-06), [RN-10](business-rules.md#rn-10).
- **Aceptación** — Gráficos y tablas concuerdan por mes, categoría y etiqueta.
- **Prueba P-013** — Ingresos 100 y gastos 30 dan balance 70 y ahorro 70 %.
- **Prueba N-013** — Sin ingresos se omite la tasa incluso si hay gastos.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-014

**Presupuestos** · Should Have

Como titular, quiero fijar límites mensuales para anticipar sobrecostos.

- **Descripción** — [RF-014](functional.md) · Crear y editar límites por categoría o etiqueta y comparar periodos con alertas configurables.
- **Dependencias** — [HU-013](#hu-013).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-06](business-rules.md#rn-06), [RN-11](business-rules.md#rn-11).
- **Aceptación** — Mostrar consumo, restante y alerta textual al alcanzar el umbral.
- **Prueba P-014** — Límite 100 y gasto 110 muestran 110 % y restante −10.
- **Prueba N-014** — Límite cero impide guardar.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-015

**Metas** · Should Have

Como titular, quiero reservar y retirar dinero para planificar una meta.

- **Descripción** — [RF-015](functional.md) · Definir nombre, descripción, objetivo, estado, fecha opcional y registrar aportes y retiros.
- **Dependencias** — [HU-013](#hu-013).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-10](business-rules.md#rn-10), [RN-11](business-rules.md#rn-11).
- **Aceptación** — Mostrar avance y proyección sin inflar patrimonio.
- **Prueba P-015** — De 100 reservar 30 para objetivo 60 deja disponible 70 y progreso 50 %.
- **Prueba N-015** — Retirar 31 de esa reserva se rechaza.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-016

**Recurrencias** · Should Have

Como titular, quiero programar recordatorios para recordar pagos sin duplicarlos.

- **Descripción** — [RF-016](functional.md) · Configurar frecuencia semanal, quincenal, mensual o anual, consultar próxima fecha, pausar, reanudar y confirmar.
- **Dependencias** — [HU-006](#hu-006).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-05](business-rules.md#rn-05), [RN-09](business-rules.md#rn-09), [RN-12](business-rules.md#rn-12).
- **Aceptación** — La fecha programada por sí sola no cambia el saldo. Una pausa suspende los avisos.
- **Prueba P-016** — El día 31 de enero de 2027 continúa el 28 de febrero y el 31 de marzo.
- **Prueba N-016** — Confirmar dos veces la misma ocurrencia solo registra un movimiento.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-017

**Intercambio CSV** · Should Have

Como titular, quiero importar y exportar movimientos para revisar datos en otro formato.

- **Descripción** — [RF-017](functional.md) · Entregar plantilla, vista previa, errores por fila, posibles duplicados y exportación propia protegida frente a fórmulas.
- **Dependencias** — [HU-007](#hu-007).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-02](business-rules.md#rn-02), [RN-09](business-rules.md#rn-09), [RN-12](business-rules.md#rn-12).
- **Aceptación** — Confirmar solo filas elegidas y válidas. Exportar texto potencialmente ejecutable como literal.
- **Prueba P-017** — Con dos filas válidas y una inválida, seleccionar una válida agrega exactamente una.
- **Prueba N-017** — Cancelar la vista previa deja cero altas incluso con filas válidas.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-018

**Preferencias** · Should Have

Como persona con baja visión, quiero personalizar la lectura y ocultar montos para consultar el resumen con privacidad.

- **Descripción** — [RF-018](functional.md) · Persistir tema claro, oscuro, contraste, tamaño, movimiento reducido y privacidad por perfil.
- **Dependencias** — [HU-013](#hu-013).
- **Recorrido** — [UC-08](use-cases.md#uc-08). **Reglas** — [RN-01](business-rules.md#rn-01), [RN-10](business-rules.md#rn-10).
- **Aceptación** — Con privacidad activa ocultar importes en pantalla, gráficos, tablas y nombres accesibles.
- **Prueba P-018** — Recargar conserva contraste y privacidad.
- **Prueba N-018** — Explorar el gráfico con lector no revela cantidades ocultas.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-019

**Personalización de cuentas** · Could Have

Como titular, quiero elegir colores e iconos para reconocer mis cuentas.

- **Descripción** — [RF-019](functional.md) · Permitir cambiar color e icono manteniendo el nombre visible.
- **Dependencias** — [HU-003](#hu-003).
- **Recorrido** — [UC-02](use-cases.md#uc-02). **Reglas** — [RN-03](business-rules.md#rn-03).
- **Aceptación** — Los cambios visuales persisten y dejan intacto el saldo.
- **Prueba P-019** — Cambiar icono sobre saldo 50 conserva 50.
- **Prueba N-019** — Sin distinguir colores se identifican las cuentas por nombre.
- **Cierre** — [Definition of Done](#definition-of-done).

## HU-020

**Ajustes** · Won't Have for Now

Como titular, quiero conciliar una diferencia para explicar un descuadre.

- **Descripción** — [RF-020](functional.md) · Registrar motivo y dirección explícita para un ajuste fuera de los informes ordinarios.
- **Dependencias** — [HU-009](#hu-009).
- **Recorrido** — [UC-06](use-cases.md#uc-06). **Reglas** — [RN-04](business-rules.md#rn-04), [RN-10](business-rules.md#rn-10).
- **Aceptación** — Un ajuste nunca altera ingresos ni gastos.
- **Prueba P-020** — Disminuir 5 sobre 50 deja 45 y gasto cero.
- **Prueba N-020** — Omitir dirección impide el ajuste.
- **Cierre** — [Definition of Done](#definition-of-done).
