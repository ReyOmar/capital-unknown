# Contrato inicial del MVP

[OpenAPI 3.1](openapi.yaml) define el contrato candidato para /api/v1. Se implementaron las rutas de sesión, perfil, cuentas, categorías, etiquetas, ingresos, gastos y transferencias. Los ejemplos sintéticos de petición, respuesta y error están en los esquemas NewTransaction, Transfer, Movement y Problem. Ver también la [especificación de referencia](https://spec.openapis.org/oas/v3.1.0.html).

## Recurrentes

GET /recurring lista recordatorios por próxima fecha y deja las pausas al final. POST /recurring devuelve el identificador de la serie con 201. Requiere accountId, categoryId, kind (INCOME o EXPENSE), description, amount positivo en texto, currency COP, firstDate y frequency (WEEKLY, EVERY_15_DAYS, MONTHLY o YEARLY). La cuenta y categoría deben ser propias, activas y compatibles.

POST /recurring/{id}/status recibe paused y version del listado. Devuelve 204. Al reanudar se conserva la fecha pendiente. La versión cambia al actualizar el estado. POST /recurring/{id}/occurrences recibe dueDate igual a nextDate. Si due es verdadero y la cuenta y categoría siguen vigentes, registra el movimiento con esa fecha y devuelve su id con 200. Una fecha futura devuelve 422. Una serie pausada, una fecha desplazada o una versión obsoleta devuelven 409. Releer la lista tras cada cambio.

Las tres escrituras aplican las reglas de sesión e intenciones. Repetir la confirmación con su clave y fecha originales devuelve el mismo id, incluso tras anular el movimiento. Otra clave para esa fecha recibe 409.

## Sesión e intenciones

1. Obtener GET /auth/csrf con cookies activas. Enviar el token en X-CSRF-TOKEN al hacer POST /auth/login. Tras el 204 renovar token y consultar GET /users/me. Cerrar con POST /auth/logout y descartar datos privados. Usar Cache-Control: no-store para token y respuestas privadas.
2. El servidor obtiene el titular de la sesión. Rechazar campos ajenos al contrato como ownerId. Cada escritura de negocio requiere sesión, CSRF y un UUID en Idempotency-Key. Reintentar con la misma clave, datos y versión recupera el resultado original. Para una intención distinta generar otra clave. Refrescar saldos después de una confirmación.
3. Enviar importes como texto decimal con punto y hasta dos decimales. Recibir dos decimales. En pantalla aplicar es-CO. Nunca convertir el importe mediante coma flotante.

## Catálogo

GET /categories y GET /tags listan elementos activos. Añadir ?archived=true para ver archivados. Cada POST recibe name, color hexadecimal #RRGGBB e icon como texto. Solo las categorías incluyen kind, con valor EXPENSE o INCOME. PATCH sobre el identificador recibe name, color, icon, archived y version. El tipo se mantiene. Los archivos son definitivos y los reintentos respetan la clave original.

Cada revisión de un ingreso o gasto guarda una categoría compatible y un conjunto de etiquetas sin duplicados. Una referencia archivada puede mantenerse al corregir la revisión inmediatamente anterior. No se permiten asignaciones nuevas de esa referencia.

## Resumen financiero

GET /dashboard usa la sesión y el mes actual de la zona del perfil. Devuelve los saldos firmados de todas las cuentas, patrimonio, disponible e indicadores del mes en COP como texto decimal. La tasa de ahorro se expresa en porcentaje y se omite sin ingresos. Los últimos cinco movimientos vigentes de cualquier mes se ordenan por fecha efectiva y creación descendentes. El límite no afecta a los totales. Sin cuentas devuelve listas vacías y totales en cero.

## Informes

GET /reports?from=2025-01&to=2025-02 compara enero y febrero con noviembre y diciembre anteriores. Ambos extremos se incluyen. Se admiten entre uno y doce meses hasta el mes local del titular. Los intervalos inválidos devuelven 400. Los campos current, previous y change contienen ingresos, gastos y balance en COP. El cambio es el importe actual menos el anterior. Los meses sin actividad figuran con ceros. Los porcentajes se calculan sobre el gasto global y se omiten los grupos cuando no hay gastos. Sin etiqueta agrupa los gastos sin etiquetas.

## Presupuestos

GET /budgets?month=2026-01 devuelve los límites del mes del titular. PUT /budgets recibe month, targetId, limit en texto decimal, currency COP y version. El servidor resuelve si targetId es una categoría de gasto o una etiqueta propia. Para crear usa version 0. Para editar envía la versión recibida. Las clasificaciones archivadas permanecen consultables y no se pueden modificar sus límites.

Una petición aceptada devuelve 200 y la versión guardada. Una versión obsoleta o una clave de reintento con otros datos devuelve 409. Una clasificación ajena o inexistente devuelve 404. Un límite cero o una clasificación incompatible devuelve 422.

La alerta threshold admite enteros entre 1 y 100 y toma 80 si se omite. GET incluye consumo, restante, porcentaje, gasto del mes anterior y variación en COP. Los estados son BELOW, WARNING, AT_LIMIT y EXCEEDED. El cliente vuelve a consultar el mes después del PUT.

## Metas

POST /goals crea una meta con name, target y currency COP. description y dueDate son opcionales. Devuelve el identificador con 201. POST /goals/{id}/entries recibe kind CONTRIBUTE o WITHDRAW, amount positivo y currency COP. Devuelve 204 y exige la misma protección CSRF e idempotencia que el resto de escrituras. Usar una clave nueva por intención. El servidor rechaza con 422 un aporte mayor que el disponible o un retiro superior a la reserva de esa meta.

GET /goals devuelve items, reserved y available. Cada objetivo incluye progreso porcentual y estado ACTIVE, OVERDUE o REACHED. monthly aparece solo si existe una fecha vigente. GET /dashboard también incluye reserved y descuenta la reserva al calcular available.

## Recorridos

- **Cuenta y catálogo.** La apertura se introduce como magnitud, incluso si es deuda. signedOpening y balance incluyen signo. Los PATCH reemplazan los campos editables e incluyen version. Archivar con archived=true. No reactivar en el MVP. La versión de la cuenta protege metadatos. El saldo suma la apertura firmada y los efectos vigentes. GET /accounts lista activas y ?archived=true lista archivadas. Cada consulta usa el titular de la sesión.
- **Ingresos y gastos.** POST /transactions crea una operación ordinaria. PATCH /transactions/{id} reemplaza campos editables. Omitir notas o etiquetas los elimina. Tipo y cuenta son inmutables. Consultar versiones en GET /transactions/{id}/history.
- **Anulaciones.** POST /transactions/{id}/void recibe version. Solo se anula una vez. Se permite anular tras archivar la cuenta. GET /transactions/{id} devuelve la última revisión incluso si se anuló. Para mostrar el saldo actualizado, consultar GET /accounts/{id} tras la confirmación.
- **Transferencia y tarjeta.** POST /transfers acepta cuenta de origen en accountId y destino en destinationId. Ambas cuentas deben ser propias, distintas y activas. Una tarjeta solo puede ser destino y un pago superior a la deuda devuelve 422 OVERPAYMENT. La respuesta 201 identifica un solo movimiento TRANSFER sin categoría y con etiquetas vacías. Filtrar por cualquiera de las dos cuentas devuelve la misma referencia. Consultarlo mediante GET /transactions/{id}. Para anular, POST /transactions/{id}/void con version revierte los dos efectos. Una transferencia se corrige anulándola y creando otra.
- **Listado.** Combinar filtros con AND. Repetir tagId para aceptar cualquiera de las etiquetas. accountId filtra por la cuenta propia. Buscar q en descripción sin distinguir mayúsculas. Fechas y montos inclusivos. Rechazar rangos invertidos. Por defecto ordenar por fecha efectiva descendente y desempatar por id en la misma dirección. Sin filtro de estado incluir anulados identificados. Primera página 0.

## Errores y acciones de la interfaz

Usar application/problem+json según [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html). Mensajes visibles en español. Omitir trazas, notas privadas y valores sensibles.

| HTTP | Interpretación y recuperación |
| --- | --- |
| 400 | Mensaje, filtro o clave inválidos. Revisar formato. |
| 401 | Autenticación requerida. Limpiar vista privada y volver a entrar. |
| 403 | CSRF rechazado. Renovar token y verificar sesión. |
| 404 | RESOURCE_NOT_FOUND para recurso ajeno o ausente. |
| 409 | STALE_VERSION exige recargar. IDEMPOTENCY_CONFLICT impide cambiar datos bajo la misma clave. |
| 422 | Regla de negocio incumplida. En cuentas se devuelve un código como INVALID_OPENING. El arreglo errors es opcional. |
| 503 | Indisponibilidad temporal. Conservar la clave para el reintento. |

El esquema valida la forma. Propiedad, fecha local, igualdad de cuentas, tipo de categoría y sobrepago requieren las [reglas transaccionales](../architecture/consistency.md).
